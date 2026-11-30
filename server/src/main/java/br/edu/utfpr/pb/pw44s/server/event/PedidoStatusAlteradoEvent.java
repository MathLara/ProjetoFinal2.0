package br.edu.utfpr.pb.pw44s.server.event;

import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;

public record PedidoStatusAlteradoEvent(Long pedidoId,
                                        StatusPedido statusAnterior,
                                        StatusPedido statusNovo,
                                        String observacao,
                                        String codigoRastreio,
                                        String clienteNome,
                                        String clienteEmail) {
}
