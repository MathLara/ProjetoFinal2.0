package br.edu.utfpr.pb.pw44s.server.model.enums;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum StatusPedido {
    AGUARDANDO_PAGAMENTO("Aguardando pagamento"),
    PAGO("Pago"),
    EM_SEPARACAO("Em separação"),
    EM_TRANSPORTE("Em transporte"),
    ENTREGUE("Entregue"),
    CANCELADO("Cancelado");

    private final String descricao;

    StatusPedido(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    private static final Map<StatusPedido, Set<StatusPedido>> TRANSICOES = new EnumMap<>(StatusPedido.class);

    static {
        TRANSICOES.put(AGUARDANDO_PAGAMENTO, EnumSet.of(PAGO, CANCELADO));
        TRANSICOES.put(PAGO, EnumSet.of(EM_SEPARACAO, CANCELADO));
        TRANSICOES.put(EM_SEPARACAO, EnumSet.of(EM_TRANSPORTE));
        TRANSICOES.put(EM_TRANSPORTE, EnumSet.of(ENTREGUE));
        TRANSICOES.put(ENTREGUE, EnumSet.noneOf(StatusPedido.class));
        TRANSICOES.put(CANCELADO, EnumSet.noneOf(StatusPedido.class));
    }

    public Set<StatusPedido> proximosStatus() {
        return EnumSet.copyOf(TRANSICOES.get(this));
    }

    public boolean podeIrPara(StatusPedido novo) {
        return TRANSICOES.get(this).contains(novo);
    }

    public boolean isFinal() {
        return TRANSICOES.get(this).isEmpty();
    }

    public boolean isVendido() {
        return this != AGUARDANDO_PAGAMENTO && this != CANCELADO;
    }
}
