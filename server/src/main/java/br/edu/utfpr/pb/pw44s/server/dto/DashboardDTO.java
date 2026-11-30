package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardDTO(long totalPedidos,
                           Map<StatusPedido, Long> pedidosPorStatus,
                           BigDecimal valorVendido12Meses,
                           long pedidosVendidos12Meses,
                           BigDecimal ticketMedio,
                           List<VendaMensalDTO> vendasMensais) {

    public record VendaMensalDTO(String mes, String rotulo, BigDecimal valor, long pedidos) {
    }
}
