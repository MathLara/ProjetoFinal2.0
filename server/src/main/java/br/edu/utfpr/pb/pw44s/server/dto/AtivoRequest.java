package br.edu.utfpr.pb.pw44s.server.dto;

import jakarta.validation.constraints.NotNull;

public record AtivoRequest(@NotNull(message = "Informe se o usuário deve ficar ativo") Boolean ativo) {
}
