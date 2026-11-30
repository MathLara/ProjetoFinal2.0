package br.edu.utfpr.pb.pw44s.server.ai;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.extern.slf4j.Slf4j;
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
public class MusicController {

    private final MusicService musicService;

    public MusicController(MusicService musicService) {
        this.musicService = musicService;
    }

    @Operation(summary = "Música com o prompt fixo", description = "Retorna a letra como texto.")
    @GetMapping("music")
    public ResponseEntity<String> generateMusic() {
        try {
            return ResponseEntity.ok(musicService.getMusic());
        } catch (Exception e) {
            throw modelError(e);
        }
    }

    @Operation(summary = "Música por gênero e tema",
            description = "Retorna título, letra, gênero e tema (saída estruturada do modelo).")
    @GetMapping("music/parameters")
    public ResponseEntity<MusicDTO> generateMusicWithParams(
            @RequestParam("genre") @NotBlank @Size(max = 60) String genre,
            @RequestParam("theme") @NotBlank @Size(max = 120) String theme) {
        try {
            return ResponseEntity.ok(musicService.getMusicByGenreAndTheme(genre.trim(), theme.trim()));
        } catch (Exception e) {
            throw modelError(e);
        }
    }

    private ResponseStatusException modelError(Exception e) {
        log.error("Erro ao gerar a música com a IA: {}", e.getMessage());
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Falha ao gerar a música. Verifique se o Ollama está em execução e se o modelo foi baixado.");
    }
}
