package br.edu.utfpr.pb.pw44s.server.ai;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class MusicService {

    public static final String BASE_MUSIC = """
            Escreva uma música do gênero Rock sobre a vida de um programador Java,
            a música deve ter 2 versos e um refrão, em português do Brasil.
            """;

    private final ChatModel chatModel;
    private final String ollamaModel;

    public MusicService(@Qualifier("ollamaChatModel") ChatModel chatModel,
                        @Value("${spring.ai.ollama.chat.options.model}") String ollamaModel) {
        this.chatModel = chatModel;
        this.ollamaModel = ollamaModel;
    }

    public String getMusic() {
        return chatModel.call(BASE_MUSIC);
    }

    public MusicDTO getMusicByGenreAndTheme(String genre, String theme) {
        BeanOutputConverter<MusicDTO> outputConverter = new BeanOutputConverter<>(MusicDTO.class);

        String promptString = """
                Escreva uma música do gênero {genre} sobre {theme}.
                A música deve ter 2 versos e um refrão e ser escrita em português do Brasil.
                O campo "title" deve conter o título, o campo "music" a letra completa
                e os campos "genre" e "theme" os valores informados.
                {format}
                """;

        PromptTemplate promptTemplate = new PromptTemplate(promptString);
        promptTemplate.add("genre", genre);
        promptTemplate.add("theme", theme);
        promptTemplate.add("format", outputConverter.getFormat());

        Prompt prompt = promptTemplate.create(OllamaChatOptions.builder()
                .model(ollamaModel)
                .format(outputConverter.getJsonSchemaMap())
                .build());

        ChatResponse response = chatModel.call(prompt);
        return outputConverter.convert(Objects.requireNonNull(
                Objects.requireNonNull(response.getResult()).getOutput().getText()));
    }
}
