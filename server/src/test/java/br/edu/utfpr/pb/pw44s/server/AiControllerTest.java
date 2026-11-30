package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public class AiControllerTest {

    @Autowired
    private TestRestTemplate rest;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;

    @MockitoBean(name = "ollamaChatModel")
    private ChatModel chatModel;

    private String token;

    @BeforeEach
    public void setUp() {
        reset(chatModel);
        userRepository.deleteAll();
        userService.save(User.builder().username("aluno1").displayName("Aluno Um").password("Senha123").build());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> login = rest.postForEntity("/login",
                new HttpEntity<>("{\"username\":\"aluno1\",\"password\":\"Senha123\"}", headers), Map.class);
        token = (String) login.getBody().get("token");
    }

    @Test
    public void music_returnsStructuredMusic() {
        when(chatModel.call(any(Prompt.class))).thenReturn(response(
                "{\"title\":\"Café e Bugs\",\"music\":\"Verso 1...\",\"genre\":\"rock\",\"theme\":\"café\"}"));

        ResponseEntity<Map> response = get("/music/parameters?genre=rock&theme=café", token, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("title")).isEqualTo("Café e Bugs");
        assertThat(response.getBody().get("genre")).isEqualTo("rock");
    }

    @Test
    public void music_withoutLogin_receivesUNAUTHORIZED() {
        ResponseEntity<Map> response = get("/music/parameters?genre=rock&theme=cafe", null, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    public void music_whenGenreIsBlank_receivesBAD_REQUEST() {
        ResponseEntity<Map> response = get("/music/parameters?genre= &theme=cafe", token, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void music_whenThemeIsTooLong_receivesBAD_REQUEST() {
        String theme = "a".repeat(121);

        ResponseEntity<Map> response = get("/music/parameters?genre=rock&theme=" + theme, token, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void music_whenModelIsUnavailable_receivesSERVICE_UNAVAILABLE() {
        when(chatModel.call(any(Prompt.class))).thenThrow(new RuntimeException("Connection refused"));

        ResponseEntity<Map> response = get("/music/parameters?genre=rock&theme=cafe", token, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    public void music_whenModelReturnsInvalidJson_receivesSERVICE_UNAVAILABLE() {
        when(chatModel.call(any(Prompt.class))).thenReturn(response("isto não é um JSON"));

        ResponseEntity<Map> response = get("/music/parameters?genre=rock&theme=cafe", token, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    public void ollamaAsk_returnsTheModelAnswer() {
        when(chatModel.call(anyString())).thenReturn("Spring Boot facilita criar aplicações Java.");

        ResponseEntity<String> response = get("/ai/ollama/ask?prompt=O que é Spring Boot?", token, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Spring Boot");
    }

    @Test
    public void ollamaAsk_withoutLogin_receivesUNAUTHORIZED() {
        ResponseEntity<String> response = get("/ai/ollama/ask?prompt=oi", null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    public void ollamaAsk_whenPromptIsTooLong_receivesBAD_REQUEST() {
        ResponseEntity<String> response = get("/ai/ollama/ask?prompt=" + "a".repeat(1001), token, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    public void ollamaAsk_whenOllamaIsDown_receivesSERVICE_UNAVAILABLE() {
        when(chatModel.call(anyString())).thenThrow(new RuntimeException("Connection refused"));

        ResponseEntity<String> response = get("/ai/ollama/ask?prompt=oi", token, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private <T> ResponseEntity<T> get(String uri, String bearerToken, Class<T> type) {
        HttpHeaders headers = new HttpHeaders();
        if (bearerToken != null) {
            headers.setBearerAuth(bearerToken);
        }
        return rest.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), type);
    }

    private ChatResponse response(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
