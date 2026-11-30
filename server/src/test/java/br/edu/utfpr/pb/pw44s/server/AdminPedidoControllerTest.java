package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.Authority;
import br.edu.utfpr.pb.pw44s.server.model.Endereco;
import br.edu.utfpr.pb.pw44s.server.model.HistoricoStatus;
import br.edu.utfpr.pb.pw44s.server.model.ItemPedido;
import br.edu.utfpr.pb.pw44s.server.model.Pedido;
import br.edu.utfpr.pb.pw44s.server.model.Product;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.model.enums.FormaPagamento;
import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;
import br.edu.utfpr.pb.pw44s.server.repository.AuthorityRepository;
import br.edu.utfpr.pb.pw44s.server.repository.DocumentoRepository;
import br.edu.utfpr.pb.pw44s.server.repository.EnderecoRepository;
import br.edu.utfpr.pb.pw44s.server.repository.HistoricoStatusRepository;
import br.edu.utfpr.pb.pw44s.server.repository.PedidoRepository;
import br.edu.utfpr.pb.pw44s.server.repository.ProductRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
@org.springframework.test.context.TestPropertySource(properties = {
        "spring.servlet.multipart.max-file-size=20MB", "spring.servlet.multipart.max-request-size=21MB"})
public class AdminPedidoControllerTest {

    private static final byte[] PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n"
            .getBytes(StandardCharsets.ISO_8859_1);
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0, 1, 2, 3, 4};

    @Autowired private TestRestTemplate rest;
    @Autowired private UserRepository userRepository;
    @Autowired private UserService userService;
    @Autowired private AuthorityRepository authorityRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private EnderecoRepository enderecoRepository;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private HistoricoStatusRepository historicoRepository;
    @Autowired private DocumentoRepository documentoRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @MockitoBean
    private JavaMailSender mailSender;

    private String adminToken;
    private String operadorToken;
    private String visualizadorToken;
    private String clienteToken;
    private User cliente;
    private Endereco endereco;
    private Product produto;

    @BeforeEach
    public void setUp() {
        reset(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));

        TestDb.clean(jdbc);

        createUser("admin@loja.com", "Administrador", "ROLE_ADMIN");
        createUser("operador@loja.com", "Operador Loja", "ROLE_OPERADOR");
        createUser("visualizador@loja.com", "Visualizador Loja", "ROLE_VISUALIZADOR");
        cliente = userRepository.findById(createUser("cliente@loja.com", "Cliente Teste", "ROLE_USER")).orElseThrow();
        adminToken = login("admin@loja.com");
        operadorToken = login("operador@loja.com");
        visualizadorToken = login("visualizador@loja.com");
        clienteToken = login("cliente@loja.com");

        endereco = enderecoRepository.save(Endereco.builder().rua("Rua A").numero("10").bairro("Centro")
                .cidade("Pato Branco").estado("PR").cep("85500-000").usuario(cliente).build());
        produto = productRepository.save(Product.builder().name("Notebook").description("Descricao")
                .price(new BigDecimal("100.00")).build());
    }

    @Test
    public void list_paginatesFiltersAndSortsOnTheServer() {
        createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");
        createPedido(StatusPedido.PAGO, 5, "50.00");
        createPedido(StatusPedido.PAGO, 10, "30.00");
        createPedido(StatusPedido.ENTREGUE, 40, "20.00");
        createPedido(StatusPedido.CANCELADO, 80, "40.00");

        Map page0 = body(get("/admin/pedidos?page=0&size=2", adminToken));
        assertThat(page0.get("totalElements")).isEqualTo(5);
        assertThat(page0.get("totalPages")).isEqualTo(3);
        assertThat((List<?>) page0.get("content")).hasSize(2);
        assertThat(valores(page0, "valorTotal")).containsExactly(10.0, 50.0);

        assertThat(valores(body(get("/admin/pedidos?status=PAGO&sort=valor,asc", adminToken)), "valorTotal"))
                .containsExactly(30.0, 50.0);
        assertThat(valores(body(get("/admin/pedidos?sort=valor,desc&size=3", adminToken)), "valorTotal"))
                .containsExactly(50.0, 40.0, 30.0);
        assertThat(body(get("/admin/pedidos?cliente=teste", adminToken)).get("totalElements")).isEqualTo(5);
        assertThat(body(get("/admin/pedidos?cliente=ninguem", adminToken)).get("totalElements")).isEqualTo(0);
        String inicio = LocalDate.now().minusDays(15).toString();
        assertThat(body(get("/admin/pedidos?dataInicio=" + inicio, adminToken)).get("totalElements")).isEqualTo(3);
        String fim = LocalDate.now().minusDays(30).toString();
        assertThat(body(get("/admin/pedidos?dataFim=" + fim, adminToken)).get("totalElements")).isEqualTo(2);
    }

    @Test
    public void list_dateRangeIncludesTheWholeFinalDay() {
        createPedido(StatusPedido.PAGO, 0, "10.00");

        String hoje = LocalDate.now().toString();
        assertThat(body(get("/admin/pedidos?dataInicio=" + hoje + "&dataFim=" + hoje, adminToken))
                .get("totalElements")).isEqualTo(1);
    }

    @Test
    public void list_withInvalidParameters_receivesBAD_REQUEST() {
        assertThat(get("/admin/pedidos?sort=usuario.password,asc", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(get("/admin/pedidos?status=XYZ", adminToken).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(get("/admin/pedidos?dataInicio=2026-12-31&dataFim=2026-01-01", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(get("/admin/pedidos?dataInicio=ontem", adminToken).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void permissions_followTheProfiles() {
        Long id = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");
        String statusPago = "{\"status\":\"PAGO\"}";

        for (String token : List.of(adminToken, operadorToken, visualizadorToken)) {
            assertThat(get("/admin/pedidos", token).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(get("/admin/pedidos/" + id, token).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(get("/admin/dashboard", token).getStatusCode()).isEqualTo(HttpStatus.OK);
        }
        assertThat(get("/admin/pedidos", clienteToken).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/admin/dashboard", clienteToken).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/admin/pedidos", null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(put("/admin/pedidos/" + id + "/status", statusPago, visualizadorToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(put("/admin/pedidos/" + id + "/status", statusPago, clienteToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(upload(id, "NOTA_FISCAL", PDF, "nf.pdf", visualizadorToken).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(pedidoRepository.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);
        assertThat(put("/admin/pedidos/" + id + "/status", statusPago, operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    public void detail_hasItemsCustomerAddressHistoryAndNextStatuses() {
        Long id = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "300.00");

        Map detalhe = body(get("/admin/pedidos/" + id, visualizadorToken));

        assertThat(detalhe.get("status")).isEqualTo("AGUARDANDO_PAGAMENTO");
        assertThat(detalhe.get("clienteNome")).isEqualTo("Cliente Teste");
        assertThat(detalhe.get("clienteEmail")).isEqualTo("cliente@loja.com");
        assertThat(((Map) detalhe.get("endereco")).get("cidade")).isEqualTo("Pato Branco");
        List<Map> itens = (List<Map>) detalhe.get("itens");
        assertThat(itens).hasSize(1);
        assertThat(itens.get(0).get("produtoNome")).isEqualTo("Notebook");
        assertThat(((List<?>) detalhe.get("historico"))).hasSize(1);
        assertThat((List<String>) detalhe.get("proximosStatus")).containsExactlyInAnyOrder("PAGO", "CANCELADO");
        assertThat((List<?>) detalhe.get("documentos")).isEmpty();
    }

    @Test
    public void detail_whenOrderDoesNotExist_receivesNOT_FOUND() {
        assertThat(get("/admin/pedidos/999999", adminToken).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void lifecycle_fullFlow_recordsHistoryAndEmailsTheCustomer() {
        Long id = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "100.00");

        assertThat(put("/admin/pedidos/" + id + "/status",
                "{\"status\":\"PAGO\",\"observacao\":\"Pix confirmado\"}", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(put("/admin/pedidos/" + id + "/status", "{\"status\":\"EM_SEPARACAO\"}", operadorToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map> semNota = put("/admin/pedidos/" + id + "/status",
                "{\"status\":\"EM_TRANSPORTE\"}", operadorToken);
        assertThat(semNota.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat((String) semNota.getBody().get("message")).contains("nota fiscal");
        assertThat(pedidoRepository.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.EM_SEPARACAO);

        assertThat(upload(id, "NOTA_FISCAL", PDF, "nf-123.pdf", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        ResponseEntity<Map> transporte = put("/admin/pedidos/" + id + "/status",
                "{\"status\":\"EM_TRANSPORTE\",\"codigoRastreio\":\"BR123456789BR\",\"observacao\":\"Transportadora X\"}",
                operadorToken);
        assertThat(transporte.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(transporte.getBody().get("codigoRastreio")).isEqualTo("BR123456789BR");

        assertThat(put("/admin/pedidos/" + id + "/status", "{\"status\":\"ENTREGUE\"}", operadorToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        List<Map> historico = (List<Map>) body(get("/admin/pedidos/" + id, adminToken)).get("historico");
        assertThat(historico).extracting(h -> h.get("statusNovo"))
                .containsExactly("AGUARDANDO_PAGAMENTO", "PAGO", "EM_SEPARACAO", "EM_TRANSPORTE", "ENTREGUE");
        assertThat(historico.get(1).get("statusAnterior")).isEqualTo("AGUARDANDO_PAGAMENTO");
        assertThat(historico.get(1).get("observacao")).isEqualTo("Pix confirmado");
        assertThat(historico.get(1).get("usuarioEmail")).isEqualTo("operador@loja.com");
        assertThat(historico.get(3).get("observacao")).isEqualTo("Transportadora X");

        verify(mailSender, times(4)).send(any(MimeMessage.class));
    }

    @Test
    public void lifecycle_invalidTransitions_receiveUNPROCESSABLE_CONTENT_andChangeNothing() {
        Long aguardando = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");
        Long pago = createPedido(StatusPedido.PAGO, 1, "10.00");
        Long separacao = createPedido(StatusPedido.EM_SEPARACAO, 1, "10.00");
        Long transporte = createPedido(StatusPedido.EM_TRANSPORTE, 1, "10.00");
        Long entregue = createPedido(StatusPedido.ENTREGUE, 1, "10.00");
        Long cancelado = createPedido(StatusPedido.CANCELADO, 1, "10.00");

        assertTransicaoInvalida(aguardando, "ENTREGUE");
        assertTransicaoInvalida(aguardando, "EM_SEPARACAO");
        assertTransicaoInvalida(aguardando, "AGUARDANDO_PAGAMENTO");
        assertTransicaoInvalida(pago, "EM_TRANSPORTE");
        assertTransicaoInvalida(pago, "ENTREGUE");
        assertTransicaoInvalida(separacao, "CANCELADO");
        assertTransicaoInvalida(separacao, "PAGO");
        assertTransicaoInvalida(transporte, "CANCELADO");
        assertTransicaoInvalida(entregue, "CANCELADO");
        assertTransicaoInvalida(entregue, "PAGO");
        assertTransicaoInvalida(cancelado, "PAGO");

        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    public void lifecycle_cancelIsAllowedFromAguardandoAndPago() {
        Long aguardando = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");
        Long pago = createPedido(StatusPedido.PAGO, 1, "10.00");

        assertThat(put("/admin/pedidos/" + aguardando + "/status", "{\"status\":\"CANCELADO\"}", adminToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(put("/admin/pedidos/" + pago + "/status",
                "{\"status\":\"CANCELADO\",\"observacao\":\"Pagamento estornado\"}", adminToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pedidoRepository.findById(pago).orElseThrow().getStatus()).isEqualTo(StatusPedido.CANCELADO);
    }

    @Test
    public void lifecycle_trackingCodeOnlyWhenSendingToTransport() {
        Long id = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");

        ResponseEntity<Map> response = put("/admin/pedidos/" + id + "/status",
                "{\"status\":\"PAGO\",\"codigoRastreio\":\"BR1\"}", adminToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(pedidoRepository.findById(id).orElseThrow().getCodigoRastreio()).isNull();
    }

    @Test
    public void lifecycle_withoutStatusOrWithUnknownStatus_receivesBAD_REQUEST() {
        Long id = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");

        assertThat(put("/admin/pedidos/" + id + "/status", "{}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(put("/admin/pedidos/" + id + "/status", "{\"status\":\"INVENTADO\"}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(put("/admin/pedidos/999999/status", "{\"status\":\"PAGO\"}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void lifecycle_whenMailServerIsDown_stillChangesTheStatus() {
        Long id = createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 1, "10.00");
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("SMTP fora do ar"))
                .when(mailSender).send(any(MimeMessage.class));

        ResponseEntity<Map> response = put("/admin/pedidos/" + id + "/status", "{\"status\":\"PAGO\"}", adminToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pedidoRepository.findById(id).orElseThrow().getStatus()).isEqualTo(StatusPedido.PAGO);
    }

    @Test
    public void documents_uploadListViewAndDownload() {
        Long id = createPedido(StatusPedido.PAGO, 1, "10.00");

        ResponseEntity<Map> criado = upload(id, "NOTA_FISCAL", PDF, "minha nota.pdf", operadorToken);

        assertThat(criado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(criado.getBody().get("tipo")).isEqualTo("NOTA_FISCAL");
        assertThat(criado.getBody().get("nomeArquivo")).isEqualTo("minha nota.pdf");
        assertThat(criado.getBody().get("contentType")).isEqualTo("application/pdf");
        assertThat(criado.getBody().get("tamanho")).isEqualTo(PDF.length);
        Number docId = (Number) criado.getBody().get("id");

        assertThat(upload(id, "COMPROVANTE_PAGAMENTO", PNG, "comprovante.png", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        List<Map> lista = (List<Map>) rest.exchange("/admin/pedidos/" + id + "/documentos", HttpMethod.GET,
                new HttpEntity<>(auth(visualizadorToken)), List.class).getBody();
        assertThat(lista).hasSize(2);

        ResponseEntity<byte[]> download = rest.exchange(
                "/admin/pedidos/" + id + "/documentos/" + docId + "/arquivo", HttpMethod.GET,
                new HttpEntity<>(auth(visualizadorToken)), byte[].class);
        assertThat(download.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(download.getBody()).isEqualTo(PDF);
        assertThat(download.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(download.getHeaders().getContentDisposition().isAttachment()).isTrue();

        ResponseEntity<byte[]> visualizar = rest.exchange(
                "/admin/pedidos/" + id + "/documentos/" + docId + "/arquivo?visualizar=true", HttpMethod.GET,
                new HttpEntity<>(auth(visualizadorToken)), byte[].class);
        assertThat(visualizar.getHeaders().getContentDisposition().isInline()).isTrue();
    }

    @Test
    public void documents_invoiceMustBeAPdf_andTheTypeComesFromTheContent() {
        Long id = createPedido(StatusPedido.PAGO, 1, "10.00");

        assertThat(upload(id, "NOTA_FISCAL", PNG, "nota.pdf", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(upload(id, "OUTRO", "isto não é um pdf, só texto".getBytes(StandardCharsets.UTF_8), "fake.pdf",
                operadorToken).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(upload(id, "OUTRO", "MZ\u0090\u0000\u0003\u0000\u0000\u0000\u0004\u0000\u0000\u0000ÿÿ"
                .getBytes(StandardCharsets.ISO_8859_1), "virus.pdf", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(documentoRepository.count()).isZero();
    }

    @Test
    public void documents_tooLargeOrEmptyFiles_areRejected() {
        Long id = createPedido(StatusPedido.PAGO, 1, "10.00");
        byte[] grande = new byte[6 * 1024 * 1024];
        System.arraycopy(PDF, 0, grande, 0, PDF.length);

        assertThat(upload(id, "OUTRO", grande, "grande.pdf", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
        assertThat(upload(id, "OUTRO", new byte[0], "vazio.pdf", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(upload(id, "TIPO_INVENTADO", PDF, "a.pdf", operadorToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(documentoRepository.count()).isZero();
    }

    @Test
    public void documents_theOriginalFileNameNeverBecomesAPath() {
        Long id = createPedido(StatusPedido.PAGO, 1, "10.00");

        ResponseEntity<Map> response = upload(id, "OUTRO", PDF, "../../etc/passwd.pdf", operadorToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().get("nomeArquivo")).isEqualTo("passwd.pdf");
        String caminho = documentoRepository.findAll().get(0).getCaminho();
        assertThat(caminho).startsWith("pedidos/" + id + "/").doesNotContain("..").doesNotContain("passwd");
    }

    @Test
    public void documents_ofAnotherOrder_areNotFound() {
        Long a = createPedido(StatusPedido.PAGO, 1, "10.00");
        Long b = createPedido(StatusPedido.PAGO, 1, "10.00");
        Number docDoA = (Number) upload(a, "OUTRO", PDF, "a.pdf", operadorToken).getBody().get("id");

        ResponseEntity<byte[]> response = rest.exchange(
                "/admin/pedidos/" + b + "/documentos/" + docDoA + "/arquivo", HttpMethod.GET,
                new HttpEntity<>(auth(adminToken)), byte[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void dashboard_totalsByStatusAndSalesByMonth() {
        createPedido(StatusPedido.AGUARDANDO_PAGAMENTO, 0, "50.00");
        createPedido(StatusPedido.CANCELADO, 0, "500.00");
        createPedido(StatusPedido.PAGO, 0, "100.00");
        createPedido(StatusPedido.ENTREGUE, 0, "300.00");
        createPedido(StatusPedido.EM_TRANSPORTE, 35, "200.00");
        createPedido(StatusPedido.ENTREGUE, 430, "999.00");

        Map dash = body(get("/admin/dashboard", visualizadorToken));

        Map porStatus = (Map) dash.get("pedidosPorStatus");
        assertThat(dash.get("totalPedidos")).isEqualTo(6);
        assertThat(porStatus.get("AGUARDANDO_PAGAMENTO")).isEqualTo(1);
        assertThat(porStatus.get("PAGO")).isEqualTo(1);
        assertThat(porStatus.get("EM_SEPARACAO")).isEqualTo(0);
        assertThat(porStatus.get("EM_TRANSPORTE")).isEqualTo(1);
        assertThat(porStatus.get("ENTREGUE")).isEqualTo(2);
        assertThat(porStatus.get("CANCELADO")).isEqualTo(1);

        List<Map> meses = (List<Map>) dash.get("vendasMensais");
        assertThat(meses).hasSize(12);
        assertThat(meses.get(11).get("mes")).isEqualTo(java.time.YearMonth.now().toString());
        assertThat(((Number) meses.get(11).get("valor")).doubleValue()).isGreaterThanOrEqualTo(400.0);
        double somaMeses = meses.stream().mapToDouble(m -> ((Number) m.get("valor")).doubleValue()).sum();
        assertThat(somaMeses).isEqualTo(600.0);
        assertThat(((Number) dash.get("valorVendido12Meses")).doubleValue()).isEqualTo(600.0);
        assertThat(dash.get("pedidosVendidos12Meses")).isEqualTo(3);
        assertThat(((Number) dash.get("ticketMedio")).doubleValue()).isEqualTo(200.0);
    }

    @Test
    public void dashboard_withoutOrders_hasZeroedTotals() {
        Map dash = body(get("/admin/dashboard", adminToken));

        assertThat(dash.get("totalPedidos")).isEqualTo(0);
        assertThat(((List<?>) dash.get("vendasMensais"))).hasSize(12);
        assertThat(((Number) dash.get("ticketMedio")).doubleValue()).isZero();
    }

    private void assertTransicaoInvalida(Long id, String novoStatus) {
        StatusPedido antes = pedidoRepository.findById(id).orElseThrow().getStatus();
        ResponseEntity<Map> response = put("/admin/pedidos/" + id + "/status",
                "{\"status\":\"" + novoStatus + "\"}", adminToken);
        assertThat(response.getStatusCode()).as("%s -> %s", antes, novoStatus)
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(pedidoRepository.findById(id).orElseThrow().getStatus()).isEqualTo(antes);
    }

    private Long createUser(String email, String nome, String authority) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Set<Authority> authorities = new HashSet<>();
            authorities.add(authorityRepository.findByAuthority(authority));
            return userService.save(User.builder().username(email).email(email).displayName(nome)
                    .password("Senha123").userAuthorities(authorities).build()).getId();
        });
    }

    private Long createPedido(StatusPedido status, int diasAtras, String valorTotal) {
        return new TransactionTemplate(transactionManager).execute(tx -> {
            Pedido pedido = Pedido.builder().data(LocalDateTime.now().minusDays(diasAtras)).status(status)
                    .valorTotal(new BigDecimal(valorTotal)).formaPagamento(FormaPagamento.PIX)
                    .usuario(cliente).endereco(endereco).build();
            ItemPedido item = ItemPedido.builder().pedido(pedido).produto(produto).quantidade(1)
                    .valor(new BigDecimal(valorTotal)).build();
            pedido.setItens(new ArrayList<>(List.of(item)));
            Pedido saved = pedidoRepository.save(pedido);
            historicoRepository.save(HistoricoStatus.builder().pedido(saved).statusAnterior(null)
                    .statusNovo(StatusPedido.AGUARDANDO_PAGAMENTO).observacao("Pedido realizado")
                    .usuario(cliente).data(saved.getData()).build());
            return saved.getId();
        });
    }

    private String login(String username) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return (String) rest.postForEntity("/login",
                new HttpEntity<>("{\"username\":\"" + username + "\",\"password\":\"Senha123\"}", headers),
                Map.class).getBody().get("token");
    }

    private HttpHeaders auth(String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }

    private ResponseEntity<Map> get(String uri, String token) {
        return rest.exchange(uri, HttpMethod.GET, new HttpEntity<>(auth(token)), Map.class);
    }

    private ResponseEntity<Map> put(String uri, String json, String token) {
        HttpHeaders headers = auth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(uri, HttpMethod.PUT, new HttpEntity<>(json, headers), Map.class);
    }

    private ResponseEntity<Map> upload(Long pedidoId, String tipo, byte[] conteudo, String nome, String token) {
        HttpHeaders headers = auth(token);
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        MultiValueMap<String, Object> corpo = new LinkedMultiValueMap<>();
        corpo.add("tipo", tipo);
        corpo.add("arquivo", new ByteArrayResource(conteudo) {
            @Override
            public String getFilename() {
                return nome;
            }
        });
        return rest.exchange("/admin/pedidos/" + pedidoId + "/documentos", HttpMethod.POST,
                new HttpEntity<>(corpo, headers), Map.class);
    }

    private Map body(ResponseEntity<Map> response) {
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private List<Double> valores(Map page, String campo) {
        return ((List<Map>) page.get("content")).stream()
                .map(m -> ((Number) m.get(campo)).doubleValue()).toList();
    }
}
