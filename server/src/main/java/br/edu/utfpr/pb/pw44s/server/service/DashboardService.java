package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.dto.DashboardDTO;
import br.edu.utfpr.pb.pw44s.server.dto.DashboardDTO.VendaMensalDTO;
import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;
import br.edu.utfpr.pb.pw44s.server.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private static final String[] MESES = {"jan", "fev", "mar", "abr", "mai", "jun",
            "jul", "ago", "set", "out", "nov", "dez"};

    private final PedidoRepository pedidoRepository;

    public DashboardService(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public DashboardDTO gerar() {
        Map<StatusPedido, Long> porStatus = new EnumMap<>(StatusPedido.class);
        for (StatusPedido status : StatusPedido.values()) {
            porStatus.put(status, 0L);
        }
        for (Object[] linha : pedidoRepository.countGroupedByStatus()) {
            porStatus.put((StatusPedido) linha[0], (Long) linha[1]);
        }
        long total = porStatus.values().stream().mapToLong(Long::longValue).sum();

        YearMonth atual = YearMonth.now();
        YearMonth primeiro = atual.minusMonths(11);
        Map<YearMonth, BigDecimal> valores = new LinkedHashMap<>();
        Map<YearMonth, Long> quantidades = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            YearMonth mes = primeiro.plusMonths(i);
            valores.put(mes, BigDecimal.ZERO);
            quantidades.put(mes, 0L);
        }

        List<StatusPedido> vendidos = Arrays.stream(StatusPedido.values()).filter(StatusPedido::isVendido).toList();
        for (Object[] linha : pedidoRepository.findDataValor(primeiro.atDay(1).atStartOfDay(), vendidos)) {
            YearMonth mes = YearMonth.from((LocalDateTime) linha[0]);
            if (valores.containsKey(mes)) {
                valores.merge(mes, (BigDecimal) linha[1], BigDecimal::add);
                quantidades.merge(mes, 1L, Long::sum);
            }
        }

        List<VendaMensalDTO> vendas = new ArrayList<>();
        BigDecimal valorTotal = BigDecimal.ZERO;
        long pedidos = 0;
        for (Map.Entry<YearMonth, BigDecimal> entrada : valores.entrySet()) {
            YearMonth mes = entrada.getKey();
            long quantidade = quantidades.get(mes);
            vendas.add(new VendaMensalDTO(mes.toString(), MESES[mes.getMonthValue() - 1] + "/" + mes.getYear(),
                    entrada.getValue(), quantidade));
            valorTotal = valorTotal.add(entrada.getValue());
            pedidos += quantidade;
        }

        BigDecimal ticketMedio = pedidos == 0
                ? BigDecimal.ZERO
                : valorTotal.divide(BigDecimal.valueOf(pedidos), 2, RoundingMode.HALF_UP);
        return new DashboardDTO(total, porStatus, valorTotal, pedidos, ticketMedio, vendas);
    }
}
