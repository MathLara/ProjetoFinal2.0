package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.Perfil;
import jakarta.validation.constraints.NotNull;

public record PerfilRequest(@NotNull(message = "Informe o perfil") Perfil perfil) {
}
