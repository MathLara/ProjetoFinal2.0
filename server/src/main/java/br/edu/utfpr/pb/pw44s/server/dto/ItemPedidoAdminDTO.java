package br.edu.utfpr.pb.pw44s.server.dto;

import java.math.BigDecimal;

public record ItemPedidoAdminDTO(Long id,
                                 Long produtoId,
                                 String produtoNome,
                                 Integer quantidade,
                                 BigDecimal valorUnitario,
                                 BigDecimal subtotal) {
}
