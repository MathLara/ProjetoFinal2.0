package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoResumoDTO(Long id,
                              LocalDateTime data,
                              StatusPedido status,
                              BigDecimal valorTotal,
                              Long clienteId,
                              String clienteNome,
                              String clienteEmail,
                              String codigoRastreio) {
}
