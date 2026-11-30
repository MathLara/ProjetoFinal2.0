package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(webEnvironment =
        SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public class UserControllerTest {

    private static final String EMAIL = "test-user@teste.com";

    @Autowired
    private TestRestTemplate testRestTemplate;

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    public void cleanUp() {
        userRepository.deleteAll();
    }

    @Test
    public void postUser_whenUserIsValid_receiveCREATED() {
        User user = createValidUser();

        restTestClient
                .post()
                .uri("/users")
                .body(user)
                .exchange()
                .expectStatus().isCreated()
                .expectBody();
    }

    @Test
    public void postUser_whenUserIsValid_userSavedToDatabase() {
        User user = createValidUser();

        testRestTemplate.postForEntity("/users", user, Object.class);

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    public void postUser_whenUserIsValid_passwordIsHashedInDatabase() {
        User user = createValidUser();

        testRestTemplate.postForEntity("/users", user, Object.class);

        List<User> users = userRepository.findAll();
        User userDB = users.get(0);

        assertThat(userDB.getPassword()).isNotEqualTo(user.getPassword());
    }

    @Test
    public void postUser_whenUserHasNullUsername_receiveBAD_REQUEST() {
        User user = createValidUser();
        user.setUsername(null);

        ResponseEntity<Object> response =
                testRestTemplate.postForEntity("/users", user, Object.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void postUser_whenUsernameIsNotAnEmail_receiveBAD_REQUEST() {
        User user = createValidUser();
        user.setUsername("nao-e-um-email");

        ResponseEntity<Object> response =
                testRestTemplate.postForEntity("/users", user, Object.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(userRepository.count()).isZero();
    }

    @Test
    public void postUser_createsInactiveUserWithoutProfile() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);

        User saved = userRepository.findUserByUsername(EMAIL);
        assertThat(saved.isAtivo()).isFalse();
        assertThat(saved.getUserAuthorities()).isEmpty();
        assertThat(saved.getEmail()).isEqualTo(EMAIL);
    }

    @Test
    public void postUser_whenEmailAlreadyExists_receiveCONFLICT() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);

        ResponseEntity<Map> response = testRestTemplate.postForEntity("/users", createValidUser(), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    public void postUser_savesTheEmailInLowerCase() {
        User user = createValidUser();
        user.setUsername("Misto.Caso@Teste.com");

        testRestTemplate.postForEntity("/users", user, Object.class);

        assertThat(userRepository.findUserByUsername("misto.caso@teste.com")).isNotNull();
    }

    @Test
    public void login_whenAccountIsInactiveAndPasswordIsRight_receivesFORBIDDENWithCode() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);

        ResponseEntity<Map> response = login(EMAIL, "P4ssword");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().get("code")).isEqualTo("CONTA_INATIVA");
    }

    @Test
    public void login_whenAccountIsInactiveAndPasswordIsWrong_doesNotRevealTheStatus() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);

        ResponseEntity<Map> response = login(EMAIL, "SenhaErrada1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().get("code")).isEqualTo("CREDENCIAIS_INVALIDAS");
    }

    @Test
    public void login_whenAccountIsActive_receivesTheToken() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);
        User saved = userRepository.findUserByUsername(EMAIL);
        saved.setAtivo(true);
        userRepository.save(saved);

        ResponseEntity<Map> response = login(EMAIL, "P4ssword");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKey("token");
    }

    @Test
    public void login_isCaseInsensitiveForTheEmail() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);
        User saved = userRepository.findUserByUsername(EMAIL);
        saved.setAtivo(true);
        userRepository.save(saved);

        assertThat(login("TEST-USER@Teste.com", "P4ssword").getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    public void token_ofAUserDeactivatedLater_stopsWorking() {
        testRestTemplate.postForEntity("/users", createValidUser(), Object.class);
        User saved = userRepository.findUserByUsername(EMAIL);
        saved.setAtivo(true);
        userRepository.save(saved);
        String token = (String) login(EMAIL, "P4ssword").getBody().get("token");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        assertThat(testRestTemplate.exchange("/auth/user-info", org.springframework.http.HttpMethod.GET,
                new HttpEntity<>(headers), Map.class).getStatusCode()).isEqualTo(HttpStatus.OK);

        saved.setAtivo(false);
        userRepository.save(saved);

        assertThat(testRestTemplate.exchange("/auth/user-info", org.springframework.http.HttpMethod.GET,
                new HttpEntity<>(headers), Map.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private ResponseEntity<Map> login(String username, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return testRestTemplate.postForEntity("/login",
                new HttpEntity<>("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}", headers),
                Map.class);
    }

    private User createValidUser() {
        return User.builder()
                .username(EMAIL)
                .displayName("test-Display")
                .password("P4ssword").build();
    }
}
