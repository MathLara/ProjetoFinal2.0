package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.AuthProvider;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.security.social.GoogleTokenVerifier;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.security.GeneralSecurityException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public class AuthSocialControllerTest {

    private static final String EMAIL = "aluno@gmail.com";

    @Autowired
    private TestRestTemplate testRestTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @BeforeEach
    public void cleanUp() {
        userRepository.deleteAll();
    }

    @Test
    public void auth_firstAccess_createsInactiveUserWithoutProfileAndReceivesFORBIDDEN() throws Exception {
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, "Aluno Teste", true));

        ResponseEntity<Map> response = postAuthSocial("Bearer tok");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().get("code")).isEqualTo("CONTA_INATIVA");
        assertThat(response.getBody()).doesNotContainKey("token");

        User saved = userRepository.findUserByUsername(EMAIL);
        assertThat(saved.getProvider()).isEqualTo(AuthProvider.google);
        assertThat(saved.getDisplayName()).isEqualTo("Aluno Teste");
        assertThat(saved.isAtivo()).isFalse();
        assertThat(saved.getUserAuthorities()).isEmpty();
    }

    @Test
    public void auth_whenGoogleUserWasActivated_returnsJwtWithTheProfile() throws Exception {
        userService.save(User.builder().username(EMAIL).displayName("Aluno Teste")
                .password("qualquer-coisa").provider(AuthProvider.google).build());
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, "Aluno Teste", true));

        ResponseEntity<Map> response = postAuthSocial("Bearer tok");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKey("token");
        Map<?, ?> user = (Map<?, ?>) response.getBody().get("user");
        assertThat(user.get("username")).isEqualTo(EMAIL);
        assertThat(user.get("authorities").toString()).contains("ROLE_USER");
    }

    @Test
    public void auth_whenCalledTwice_doesNotDuplicateUser() throws Exception {
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, "Aluno Teste", true));

        postAuthSocial("Bearer tok");
        ResponseEntity<Map> second = postAuthSocial("Bearer tok");

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    public void auth_whenNameIsMissing_usesEmailAsDisplayName() throws Exception {
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, null, true));

        postAuthSocial("Bearer tok");

        assertThat(userRepository.findUserByUsername(EMAIL).getDisplayName()).isEqualTo(EMAIL);
    }

    @Test
    public void auth_whenEmailBelongsToPasswordUser_receivesCONFLICT() throws Exception {
        userService.save(User.builder()
                .username(EMAIL).displayName("Aluno Local").password("Senha123").build());
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, "Aluno Teste", true));

        ResponseEntity<Map> response = postAuthSocial("Bearer tok");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    public void auth_whenGoogleTokenIsInvalid_receivesUNAUTHORIZED() throws Exception {
        when(googleTokenVerifier.verify("ruim")).thenThrow(new GeneralSecurityException("invalid"));

        ResponseEntity<Map> response = postAuthSocial("Bearer ruim");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(userRepository.count()).isZero();
    }

    @Test
    public void auth_whenEmailIsNotVerified_receivesUNAUTHORIZED() throws Exception {
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, "Aluno Teste", false));

        ResponseEntity<Map> response = postAuthSocial("Bearer tok");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(userRepository.count()).isZero();
    }

    @Test
    public void auth_whenHeaderIsMissing_receivesUNAUTHORIZED() {
        ResponseEntity<Map> response = postAuthSocial(null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    public void login_whenGoogleUserTriesPasswordLogin_receivesUNAUTHORIZED() throws Exception {
        when(googleTokenVerifier.verify("tok")).thenReturn(payload(EMAIL, "Aluno Teste", true));
        postAuthSocial("Bearer tok");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        for (String guess : List.of("P4ssword", "Senha123", "")) {
            ResponseEntity<String> response = testRestTemplate.postForEntity("/login",
                    new HttpEntity<>("{\"username\":\"" + EMAIL + "\",\"password\":\"" + guess + "\"}", headers),
                    String.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
    }

    private ResponseEntity<Map> postAuthSocial(String idTokenHeader) {
        HttpHeaders headers = new HttpHeaders();
        if (idTokenHeader != null) {
            headers.set("Auth-Id-Token", idTokenHeader);
        }
        return testRestTemplate.exchange("/auth-social", org.springframework.http.HttpMethod.POST,
                new HttpEntity<>(headers), Map.class);
    }

    private Payload payload(String email, String name, boolean emailVerified) {
        Payload payload = new Payload();
        payload.setEmail(email);
        payload.setEmailVerified(emailVerified);
        if (name != null) {
            payload.set("name", name);
        }
        return payload;
    }
}
