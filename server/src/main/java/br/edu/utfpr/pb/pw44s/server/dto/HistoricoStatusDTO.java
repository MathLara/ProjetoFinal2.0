package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;

import java.time.LocalDateTime;

public record HistoricoStatusDTO(Long id,
                                 StatusPedido statusAnterior,
                                 StatusPedido statusNovo,
                                 String observacao,
                                 String usuarioNome,
                                 String usuarioEmail,
                                 LocalDateTime data) {
}
