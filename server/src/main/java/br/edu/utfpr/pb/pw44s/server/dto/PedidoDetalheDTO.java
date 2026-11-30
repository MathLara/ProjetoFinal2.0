package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.enums.FormaPagamento;
import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record PedidoDetalheDTO(Long id,
                               LocalDateTime data,
                               StatusPedido status,
                               BigDecimal valorTotal,
                               FormaPagamento formaPagamento,
                               String codigoRastreio,
                               Long clienteId,
                               String clienteNome,
                               String clienteEmail,
                               EnderecoDTO endereco,
                               List<ItemPedidoAdminDTO> itens,
                               List<DocumentoDTO> documentos,
                               List<HistoricoStatusDTO> historico,
                               Set<StatusPedido> proximosStatus) {
}
