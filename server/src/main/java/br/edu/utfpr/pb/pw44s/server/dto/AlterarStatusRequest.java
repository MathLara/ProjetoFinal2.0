package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AlterarStatusRequest(
        @NotNull(message = "Informe o novo status") StatusPedido status,
        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres") String observacao,
        @Size(max = 100, message = "O código de rastreio deve ter no máximo 100 caracteres") String codigoRastreio) {
}
