package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.Authority;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.AuthorityRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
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

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public class AdminUsuarioControllerTest {

    @Autowired
    private TestRestTemplate rest;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private AuthorityRepository authorityRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @MockitoBean
    private JavaMailSender mailSender;

    private String adminToken;

    @BeforeEach
    public void setUp() {
        reset(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        TestDb.clean(jdbc);
        createUser("admin@loja.com", "Administrador", "ROLE_ADMIN", true);
        adminToken = login("admin@loja.com");
    }

    @Test
    public void list_isPaginatedAndSortedOnTheServer() {
        for (int i = 1; i <= 5; i++) {
            createUser("cliente" + i + "@loja.com", "Cliente " + i, "ROLE_USER", true);
        }

        ResponseEntity<Map> page0 = get("/admin/usuarios?page=0&size=2&sort=nome,desc", adminToken);
        ResponseEntity<Map> page1 = get("/admin/usuarios?page=1&size=2&sort=nome,desc", adminToken);

        assertThat(page0.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(page0.getBody().get("totalElements")).isEqualTo(6);
        assertThat(page0.getBody().get("totalPages")).isEqualTo(3);
        List<Map> content0 = (List<Map>) page0.getBody().get("content");
        List<Map> content1 = (List<Map>) page1.getBody().get("content");
        assertThat(content0).hasSize(2);
        assertThat(content0.get(0).get("nome")).isEqualTo("Cliente 5");
        assertThat(content1.get(0).get("nome")).isEqualTo("Cliente 3");
    }

    @Test
    public void list_filtersBySearchAndActive() {
        createUser("maria@loja.com", "Maria Silva", "ROLE_USER", true);
        createUser("pendente@loja.com", "Joao Pendente", null, false);

        List<Map> byName = (List<Map>) get("/admin/usuarios?busca=maria", adminToken).getBody().get("content");
        List<Map> inactive = (List<Map>) get("/admin/usuarios?ativo=false", adminToken).getBody().get("content");

        assertThat(byName).hasSize(1);
        assertThat(byName.get(0).get("email")).isEqualTo("maria@loja.com");
        assertThat(inactive).hasSize(1);
        assertThat(inactive.get(0).get("perfil")).isNull();
    }

    @Test
    public void list_whenSortFieldIsNotAllowed_receivesBAD_REQUEST() {
        assertThat(get("/admin/usuarios?sort=password,asc", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void list_neverExposesThePassword() {
        Map first = ((List<Map>) get("/admin/usuarios", adminToken).getBody().get("content")).get(0);

        assertThat(first).doesNotContainKeys("password", "senha");
    }

    @Test
    public void list_asOperadorOrVisualizadorOrClient_receivesFORBIDDEN() {
        createUser("op@loja.com", "Operador", "ROLE_OPERADOR", true);
        createUser("vis@loja.com", "Visualizador", "ROLE_VISUALIZADOR", true);
        createUser("cli@loja.com", "Cliente", "ROLE_USER", true);

        assertThat(get("/admin/usuarios", login("op@loja.com")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/admin/usuarios", login("vis@loja.com")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/admin/usuarios", login("cli@loja.com")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    public void list_withoutLogin_receivesUNAUTHORIZED() {
        assertThat(get("/admin/usuarios", null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    public void activate_withoutProfile_receivesUNPROCESSABLE_ENTITY() {
        Long id = createUser("novo@loja.com", "Novo Usuario", null, false);

        ResponseEntity<Map> response = put("/admin/usuarios/" + id + "/ativo", "{\"ativo\":true}", adminToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(userRepository.findById(id).orElseThrow().isAtivo()).isFalse();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    public void setProfileThenActivate_works_andTheUserIsNotifiedByEmail() {
        Long id = createUser("novo@loja.com", "Novo Usuario", null, false);

        ResponseEntity<Map> perfil = put("/admin/usuarios/" + id + "/perfil", "{\"perfil\":\"OPERADOR\"}", adminToken);
        ResponseEntity<Map> ativo = put("/admin/usuarios/" + id + "/ativo", "{\"ativo\":true}", adminToken);

        assertThat(perfil.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(perfil.getBody().get("perfil")).isEqualTo("OPERADOR");
        assertThat(ativo.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ativo.getBody().get("ativo")).isEqualTo(true);
        verify(mailSender).send(any(MimeMessage.class));
        assertThat(login("novo@loja.com")).isNotNull();
    }

    @Test
    public void activate_whenMailServerIsDown_stillActivatesTheUser() {
        Long id = createUser("novo@loja.com", "Novo Usuario", "ROLE_VISUALIZADOR", false);
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("SMTP fora do ar"))
                .when(mailSender).send(any(MimeMessage.class));

        ResponseEntity<Map> response = put("/admin/usuarios/" + id + "/ativo", "{\"ativo\":true}", adminToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(userRepository.findById(id).orElseThrow().isAtivo()).isTrue();
    }

    @Test
    public void deactivate_doesNotSendEmail_andBlocksTheUser() {
        Long id = createUser("cli@loja.com", "Cliente", "ROLE_USER", true);

        ResponseEntity<Map> response = put("/admin/usuarios/" + id + "/ativo", "{\"ativo\":false}", adminToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(mailSender, never()).send(any(MimeMessage.class));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> login = rest.postForEntity("/login",
                new HttpEntity<>("{\"username\":\"cli@loja.com\",\"password\":\"Senha123\"}", headers), Map.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    public void admin_cannotChangeOwnStateOrProfile() {
        Long ownId = userRepository.findUserByUsername("admin@loja.com").getId();

        assertThat(put("/admin/usuarios/" + ownId + "/ativo", "{\"ativo\":false}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(put("/admin/usuarios/" + ownId + "/perfil", "{\"perfil\":\"CLIENTE\"}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    public void setProfile_whenUserDoesNotExist_receivesNOT_FOUND() {
        assertThat(put("/admin/usuarios/999999/perfil", "{\"perfil\":\"ADMIN\"}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void setProfile_withInvalidValue_receivesBAD_REQUEST() {
        Long id = createUser("cli@loja.com", "Cliente", "ROLE_USER", true);

        assertThat(put("/admin/usuarios/" + id + "/perfil", "{\"perfil\":\"SUPER\"}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(put("/admin/usuarios/" + id + "/perfil", "{}", adminToken).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private Long createUser(String email, String nome, String authority, boolean ativo) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            User user = User.builder().username(email).email(email).displayName(nome)
                    .password("Senha123").ativo(ativo).build();
            if (authority != null) {
                Set<Authority> authorities = new HashSet<>();
                authorities.add(authorityRepository.findByAuthority(authority));
                user.setUserAuthorities(authorities);
                return userService.save(user).getId();
            }
            user.setPassword(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("Senha123"));
            user.setUserAuthorities(new HashSet<>());
            return userRepository.save(user).getId();
        });
    }

    private String login(String username) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> response = rest.postForEntity("/login",
                new HttpEntity<>("{\"username\":\"" + username + "\",\"password\":\"Senha123\"}", headers), Map.class);
        return (String) response.getBody().get("token");
    }

    private ResponseEntity<Map> get(String uri, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return rest.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    }

    private ResponseEntity<Map> put(String uri, String json, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return rest.exchange(uri, HttpMethod.PUT, new HttpEntity<>(json, headers), Map.class);
    }
}
