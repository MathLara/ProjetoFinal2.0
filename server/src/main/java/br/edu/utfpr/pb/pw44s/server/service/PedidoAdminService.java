package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.dto.AlterarStatusRequest;
import br.edu.utfpr.pb.pw44s.server.dto.DocumentoDTO;
import br.edu.utfpr.pb.pw44s.server.dto.EnderecoDTO;
import br.edu.utfpr.pb.pw44s.server.dto.HistoricoStatusDTO;
import br.edu.utfpr.pb.pw44s.server.dto.ItemPedidoAdminDTO;
import br.edu.utfpr.pb.pw44s.server.dto.PageResponse;
import br.edu.utfpr.pb.pw44s.server.dto.PedidoDetalheDTO;
import br.edu.utfpr.pb.pw44s.server.dto.PedidoResumoDTO;
import br.edu.utfpr.pb.pw44s.server.error.BadRequestException;
import br.edu.utfpr.pb.pw44s.server.error.BusinessRuleException;
import br.edu.utfpr.pb.pw44s.server.error.NotFoundException;
import br.edu.utfpr.pb.pw44s.server.event.PedidoStatusAlteradoEvent;
import br.edu.utfpr.pb.pw44s.server.model.Documento;
import br.edu.utfpr.pb.pw44s.server.model.Endereco;
import br.edu.utfpr.pb.pw44s.server.model.HistoricoStatus;
import br.edu.utfpr.pb.pw44s.server.model.ItemPedido;
import br.edu.utfpr.pb.pw44s.server.model.Pedido;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;
import br.edu.utfpr.pb.pw44s.server.model.enums.TipoDocumento;
import br.edu.utfpr.pb.pw44s.server.repository.DocumentoRepository;
import br.edu.utfpr.pb.pw44s.server.repository.HistoricoStatusRepository;
import br.edu.utfpr.pb.pw44s.server.repository.PedidoRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.storage.DocumentTypeDetector;
import br.edu.utfpr.pb.pw44s.server.storage.DocumentTypeDetector.DetectedDocument;
import br.edu.utfpr.pb.pw44s.server.storage.StorageException;
import br.edu.utfpr.pb.pw44s.server.storage.StorageService;
import br.edu.utfpr.pb.pw44s.server.util.PageableUtils;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static br.edu.utfpr.pb.pw44s.server.util.AuditLog.AUDIT;

@Service
public class PedidoAdminService {

    public static final long TAMANHO_MAXIMO = 5L * 1024 * 1024;

    private static final Map<String, String> ORDENACAO = Map.of(
            "id", "id", "data", "data", "status", "status", "valor", "valorTotal",
            "cliente", "usuario.displayName");

    private final PedidoRepository pedidoRepository;
    private final HistoricoStatusRepository historicoRepository;
    private final DocumentoRepository documentoRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<StorageService> storageProvider;
    private final ApplicationEventPublisher events;

    public PedidoAdminService(PedidoRepository pedidoRepository,
                              HistoricoStatusRepository historicoRepository,
                              DocumentoRepository documentoRepository,
                              UserRepository userRepository,
                              ObjectProvider<StorageService> storageProvider,
                              ApplicationEventPublisher events) {
        this.pedidoRepository = pedidoRepository;
        this.historicoRepository = historicoRepository;
        this.documentoRepository = documentoRepository;
        this.userRepository = userRepository;
        this.storageProvider = storageProvider;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<PedidoResumoDTO> listar(StatusPedido status, String cliente,
                                                LocalDate dataInicio, LocalDate dataFim, Pageable pageable) {
        if (dataInicio != null && dataFim != null && dataFim.isBefore(dataInicio)) {
            throw new BadRequestException("A data final não pode ser anterior à data inicial.");
        }
        Pageable restrito = PageableUtils.restrictSort(pageable, ORDENACAO, Sort.by("data").descending());

        Specification<Pedido> spec = (root, query, cb) -> {
            Join<Pedido, User> usuario = root.join("usuario", JoinType.LEFT);
            List<Predicate> predicados = new ArrayList<>();
            if (status != null) {
                predicados.add(cb.equal(root.get("status"), status));
            }
            if (cliente != null && !cliente.isBlank()) {
                String like = "%" + cliente.trim().toLowerCase(Locale.ROOT) + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(usuario.get("displayName")), like),
                        cb.like(cb.lower(usuario.get("email")), like)));
            }
            if (dataInicio != null) {
                predicados.add(cb.greaterThanOrEqualTo(root.get("data"), dataInicio.atStartOfDay()));
            }
            if (dataFim != null) {
                predicados.add(cb.lessThan(root.get("data"), dataFim.plusDays(1).atStartOfDay()));
            }
            return cb.and(predicados.toArray(new Predicate[0]));
        };

        Page<Pedido> pagina = pedidoRepository.findAll(spec, restrito);
        return PageResponse.of(pagina, PedidoAdminService::toResumo);
    }

    @Transactional(readOnly = true)
    public PedidoDetalheDTO detalhar(Long id) {
        return toDetalhe(buscar(id));
    }

    @Transactional
    public PedidoDetalheDTO alterarStatus(Long id, AlterarStatusRequest request, String usuarioLogado) {
        Pedido pedido = pedidoRepository.findWithLockById(id)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado."));

        StatusPedido atual = pedido.getStatus();
        StatusPedido novo = request.status();
        String rastreio = vazioParaNull(request.codigoRastreio());

        if (atual.isFinal()) {
            throw new BusinessRuleException("O pedido está " + atual.getDescricao().toLowerCase(Locale.ROOT)
                    + " (situação final) e não pode mais ser alterado.");
        }
        if (atual == novo) {
            throw new BusinessRuleException("O pedido já está na situação " + novo.getDescricao() + ".");
        }
        if (!atual.podeIrPara(novo)) {
            throw new BusinessRuleException("Transição inválida: de " + atual + " para " + novo
                    + ". A partir de " + atual + " só é possível ir para " + atual.proximosStatus() + ".");
        }
        if (novo == StatusPedido.EM_TRANSPORTE
                && !documentoRepository.existsByPedidoIdAndTipo(id, TipoDocumento.NOTA_FISCAL)) {
            throw new BusinessRuleException(
                    "Para enviar o pedido para transporte, anexe antes a nota fiscal (PDF).");
        }
        if (rastreio != null && novo != StatusPedido.EM_TRANSPORTE) {
            throw new BusinessRuleException("O código de rastreio só pode ser informado ao enviar o pedido para transporte.");
        }

        User responsavel = userRepository.findUserByUsername(usuarioLogado);
        pedido.setStatus(novo);
        if (rastreio != null) {
            pedido.setCodigoRastreio(rastreio);
        }
        pedidoRepository.save(pedido);

        historicoRepository.save(HistoricoStatus.builder()
                .pedido(pedido)
                .statusAnterior(atual)
                .statusNovo(novo)
                .observacao(vazioParaNull(request.observacao()))
                .usuario(responsavel)
                .data(LocalDateTime.now())
                .build());

        AUDIT.info("PEDIDO STATUS pedido={} de={} para={} por={} rastreio={} obs='{}'", id, atual, novo,
                usuarioLogado, rastreio, request.observacao());

        User cliente = pedido.getUsuario();
        events.publishEvent(new PedidoStatusAlteradoEvent(id, atual, novo, vazioParaNull(request.observacao()),
                pedido.getCodigoRastreio(),
                cliente != null ? cliente.getDisplayName() : "cliente",
                cliente != null ? cliente.getEmail() : null));

        return toDetalhe(pedido);
    }

    @Transactional
    public DocumentoDTO anexar(Long pedidoId, TipoDocumento tipo, MultipartFile arquivo, String usuarioLogado) {
        Pedido pedido = buscar(pedidoId);

        if (arquivo == null || arquivo.isEmpty()) {
            throw new BadRequestException("Envie um arquivo.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE,
                    "O arquivo excede o tamanho máximo de 5 MB.");
        }
        byte[] conteudo;
        try {
            conteudo = arquivo.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Não foi possível ler o arquivo enviado.");
        }
        DetectedDocument detectado = DocumentTypeDetector.detect(conteudo)
                .orElseThrow(() -> new BadRequestException("Tipo de arquivo não permitido. Envie PDF, JPEG ou PNG."));
        if (tipo == TipoDocumento.NOTA_FISCAL && !detectado.isPdf()) {
            throw new BadRequestException("A nota fiscal deve ser um arquivo PDF.");
        }

        StorageService storage = storageProvider.getIfAvailable();
        if (storage == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "O armazenamento de arquivos não está configurado.");
        }
        String caminho = "pedidos/" + pedidoId + "/" + UUID.randomUUID().toString().replace("-", "")
                + "." + detectado.extension();
        try {
            storage.putObject(caminho, conteudo, detectado.contentType());
        } catch (StorageException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Armazenamento de arquivos indisponível.");
        }

        Documento documento = documentoRepository.save(Documento.builder()
                .pedido(pedido)
                .tipo(tipo)
                .nomeArquivo(nomeSeguro(arquivo.getOriginalFilename(), detectado.extension()))
                .caminho(caminho)
                .contentType(detectado.contentType())
                .tamanho((long) conteudo.length)
                .usuario(userRepository.findUserByUsername(usuarioLogado))
                .dataUpload(LocalDateTime.now())
                .build());

        AUDIT.info("PEDIDO DOCUMENTO pedido={} tipo={} arquivo='{}' bytes={} por={}", pedidoId, tipo,
                documento.getNomeArquivo(), conteudo.length, usuarioLogado);
        return toDocumentoDto(documento);
    }

    @Transactional(readOnly = true)
    public List<DocumentoDTO> listarDocumentos(Long pedidoId) {
        buscar(pedidoId);
        return documentoRepository.findByPedidoIdOrderByDataUploadDescIdDesc(pedidoId).stream()
                .map(PedidoAdminService::toDocumentoDto).toList();
    }

    @Transactional(readOnly = true)
    public DocumentoConteudo baixar(Long pedidoId, Long documentoId) {
        Documento documento = documentoRepository.findByIdAndPedidoId(documentoId, pedidoId)
                .orElseThrow(() -> new NotFoundException("Documento não encontrado."));
        StorageService storage = storageProvider.getIfAvailable();
        if (storage == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "O armazenamento de arquivos não está configurado.");
        }
        try {
            byte[] conteudo = storage.getObject(documento.getCaminho())
                    .orElseThrow(() -> new NotFoundException("O arquivo do documento não foi encontrado."));
            return new DocumentoConteudo(documento.getNomeArquivo(), documento.getContentType(), conteudo);
        } catch (StorageException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Armazenamento de arquivos indisponível.");
        }
    }

    private Pedido buscar(Long id) {
        return pedidoRepository.findById(id).orElseThrow(() -> new NotFoundException("Pedido não encontrado."));
    }

    private static String vazioParaNull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static String nomeSeguro(String original, String extensao) {
        String nome = original == null ? "" : original.replace('\\', '/');
        nome = nome.substring(nome.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").trim();
        if (nome.isEmpty()) {
            nome = "arquivo." + extensao;
        }
        return nome.length() > 255 ? nome.substring(nome.length() - 255) : nome;
    }

    static PedidoResumoDTO toResumo(Pedido p) {
        User c = p.getUsuario();
        return new PedidoResumoDTO(p.getId(), p.getData(), p.getStatus(), p.getValorTotal(),
                c != null ? c.getId() : null, c != null ? c.getDisplayName() : null,
                c != null ? c.getEmail() : null, p.getCodigoRastreio());
    }

    private PedidoDetalheDTO toDetalhe(Pedido p) {
        User c = p.getUsuario();
        List<ItemPedidoAdminDTO> itens = p.getItens() == null ? List.of() : p.getItens().stream()
                .map(PedidoAdminService::toItemDto).toList();
        List<DocumentoDTO> documentos = documentoRepository.findByPedidoIdOrderByDataUploadDescIdDesc(p.getId())
                .stream().map(PedidoAdminService::toDocumentoDto).toList();
        List<HistoricoStatusDTO> historico = historicoRepository.findByPedidoIdOrderByDataAscIdAsc(p.getId())
                .stream().map(PedidoAdminService::toHistoricoDto).toList();
        return new PedidoDetalheDTO(p.getId(), p.getData(), p.getStatus(), p.getValorTotal(), p.getFormaPagamento(),
                p.getCodigoRastreio(), c != null ? c.getId() : null, c != null ? c.getDisplayName() : null,
                c != null ? c.getEmail() : null, toEnderecoDto(p.getEndereco()), itens, documentos, historico,
                p.getStatus().proximosStatus());
    }

    private static ItemPedidoAdminDTO toItemDto(ItemPedido i) {
        var produto = i.getProduto();
        return new ItemPedidoAdminDTO(i.getId(), produto != null ? produto.getId() : null,
                produto != null ? produto.getName() : null, i.getQuantidade(), i.getValor(),
                i.getValor().multiply(java.math.BigDecimal.valueOf(i.getQuantidade())));
    }

    private static HistoricoStatusDTO toHistoricoDto(HistoricoStatus h) {
        User u = h.getUsuario();
        return new HistoricoStatusDTO(h.getId(), h.getStatusAnterior(), h.getStatusNovo(), h.getObservacao(),
                u != null ? u.getDisplayName() : null, u != null ? u.getEmail() : null, h.getData());
    }

    private static DocumentoDTO toDocumentoDto(Documento d) {
        User u = d.getUsuario();
        return new DocumentoDTO(d.getId(), d.getTipo(), d.getNomeArquivo(), d.getContentType(), d.getTamanho(),
                u != null ? u.getDisplayName() : null, d.getDataUpload());
    }

    private static EnderecoDTO toEnderecoDto(Endereco e) {
        if (e == null) {
            return null;
        }
        return EnderecoDTO.builder().id(e.getId()).rua(e.getRua()).numero(e.getNumero()).bairro(e.getBairro())
                .cidade(e.getCidade()).estado(e.getEstado()).cep(e.getCep()).build();
    }
}
