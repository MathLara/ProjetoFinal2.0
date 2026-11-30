package br.edu.utfpr.pb.pw44s.server.controller;

import br.edu.utfpr.pb.pw44s.server.dto.AlterarStatusRequest;
import br.edu.utfpr.pb.pw44s.server.dto.DocumentoDTO;
import br.edu.utfpr.pb.pw44s.server.dto.PageResponse;
import br.edu.utfpr.pb.pw44s.server.dto.PedidoDetalheDTO;
import br.edu.utfpr.pb.pw44s.server.dto.PedidoResumoDTO;
import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;
import br.edu.utfpr.pb.pw44s.server.model.enums.TipoDocumento;
import br.edu.utfpr.pb.pw44s.server.service.DocumentoConteudo;
import br.edu.utfpr.pb.pw44s.server.service.PedidoAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Administração - Pedidos")
@RestController
@RequestMapping("admin/pedidos")
public class AdminPedidoController {

    private final PedidoAdminService pedidoService;

    public AdminPedidoController(PedidoAdminService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Operation(summary = "Lista pedidos (paginado, com filtros)",
            description = "Filtros: status, cliente (nome ou e-mail), dataInicio e dataFim (AAAA-MM-DD). "
                    + "Paginação e ordenação no servidor: ?page=0&size=10&sort=data,desc "
                    + "(campos: id, data, status, valor, cliente).")
    @GetMapping
    public ResponseEntity<PageResponse<PedidoResumoDTO>> listar(
            @RequestParam(required = false) StatusPedido status,
            @RequestParam(required = false) String cliente,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            Pageable pageable) {
        return ResponseEntity.ok(pedidoService.listar(status, cliente, dataInicio, dataFim, pageable));
    }

    @Operation(summary = "Detalhe do pedido",
            description = "Itens, cliente, valores, anexos, histórico e as situações permitidas a seguir.")
    @GetMapping("{id}")
    public ResponseEntity<PedidoDetalheDTO> detalhar(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.detalhar(id));
    }

    @Operation(summary = "Altera o status do pedido",
            description = "Valida o ciclo de vida (transição inválida: 422). Para EM_TRANSPORTE é obrigatória a nota fiscal "
                    + "anexada; o código de rastreio é opcional. Registra o histórico e envia e-mail ao cliente.")
    @PutMapping("{id}/status")
    public ResponseEntity<PedidoDetalheDTO> alterarStatus(@PathVariable Long id,
                                                          @RequestBody @Valid AlterarStatusRequest request,
                                                          Authentication authentication) {
        return ResponseEntity.ok(pedidoService.alterarStatus(id, request, authentication.getName()));
    }

    @Operation(summary = "Anexa um documento ao pedido",
            description = "multipart/form-data com os campos tipo (NOTA_FISCAL, COMPROVANTE_PAGAMENTO ou OUTRO) e arquivo "
                    + "(PDF, JPEG ou PNG, até 5 MB). A nota fiscal deve ser PDF.")
    @PostMapping(value = "{id}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentoDTO> anexar(@PathVariable Long id,
                                               @RequestParam("tipo") TipoDocumento tipo,
                                               @RequestPart("arquivo") MultipartFile arquivo,
                                               Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pedidoService.anexar(id, tipo, arquivo, authentication.getName()));
    }

    @Operation(summary = "Lista os documentos do pedido")
    @GetMapping("{id}/documentos")
    public ResponseEntity<List<DocumentoDTO>> listarDocumentos(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.listarDocumentos(id));
    }

    @Operation(summary = "Baixa (ou visualiza) um documento do pedido",
            description = "Com visualizar=true o arquivo é exibido no navegador; caso contrário, é baixado.")
    @GetMapping("{id}/documentos/{documentoId}/arquivo")
    public ResponseEntity<byte[]> baixar(@PathVariable Long id,
                                         @PathVariable Long documentoId,
                                         @RequestParam(defaultValue = "false") boolean visualizar) {
        DocumentoConteudo arquivo = pedidoService.baixar(id, documentoId);
        ContentDisposition disposicao = (visualizar ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(arquivo.nomeArquivo(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
                .body(arquivo.conteudo());
    }
}
