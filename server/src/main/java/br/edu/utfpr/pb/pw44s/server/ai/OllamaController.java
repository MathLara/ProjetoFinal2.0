package br.edu.utfpr.pb.pw44s.server.ai;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Tag(name = "IA")
@RestController
@RequestMapping("ai/ollama")
public class OllamaController {

    private final ChatModel ollamaChatModel;

    public OllamaController(@Qualifier("ollamaChatModel") ChatModel ollamaChatModel) {
        this.ollamaChatModel = ollamaChatModel;
    }

    @Operation(summary = "Pergunta livre ao modelo local (Ollama)")
    @GetMapping("ask")
    public ResponseEntity<String> ask(
            @RequestParam(defaultValue = "Responda em uma frase: o que é Spring Boot?")
            @NotBlank @Size(max = 1000) String prompt) {
        try {
            return ResponseEntity.ok(ollamaChatModel.call(prompt));
        } catch (Exception e) {
            log.error("Erro ao receber a resposta do Ollama: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Falha ao conectar-se com o Ollama.");
        }
    }
}
