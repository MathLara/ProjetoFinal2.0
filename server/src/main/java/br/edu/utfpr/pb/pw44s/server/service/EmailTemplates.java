package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.event.PedidoStatusAlteradoEvent;
import br.edu.utfpr.pb.pw44s.server.event.UsuarioAtivadoEvent;
import org.springframework.web.util.HtmlUtils;

public final class EmailTemplates {

    private EmailTemplates() {
    }

    public static String assuntoPedido(PedidoStatusAlteradoEvent e) {
        return "Pedido #" + e.pedidoId() + ": " + e.statusNovo().getDescricao();
    }

    public static String pedido(PedidoStatusAlteradoEvent e, String clientUrl) {
        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto\">");
        html.append("<h2>Atualização do seu pedido #").append(e.pedidoId()).append("</h2>");
        html.append("<p>Olá, ").append(escape(e.clienteNome())).append("!</p>");
        html.append("<p>A situação do seu pedido mudou");
        if (e.statusAnterior() != null) {
            html.append(" de <b>").append(e.statusAnterior().getDescricao()).append("</b>");
        }
        html.append(" para <b>").append(e.statusNovo().getDescricao()).append("</b>.</p>");
        if (e.codigoRastreio() != null && !e.codigoRastreio().isBlank()) {
            html.append("<p>Código de rastreio: <b>").append(escape(e.codigoRastreio())).append("</b></p>");
        }
        if (e.observacao() != null && !e.observacao().isBlank()) {
            html.append("<p>Observação: ").append(escape(e.observacao())).append("</p>");
        }
        html.append("<p><a href=\"").append(escape(clientUrl)).append("/orders\">Acompanhar meus pedidos</a></p>");
        html.append("<hr><small>Esta é uma mensagem automática da loja.</small></div>");
        return html.toString();
    }

    public static String assuntoAtivacao() {
        return "Sua conta foi ativada";
    }

    public static String ativacao(UsuarioAtivadoEvent e, String clientUrl) {
        return "<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto\">"
                + "<h2>Conta ativada</h2>"
                + "<p>Olá, " + escape(e.nome()) + "!</p>"
                + "<p>Sua conta foi ativada por um administrador com o perfil <b>" + escape(e.perfil()) + "</b>.</p>"
                + "<p><a href=\"" + escape(clientUrl) + "/login\">Entrar no sistema</a></p>"
                + "<hr><small>Esta é uma mensagem automática da loja.</small></div>";
    }

    private static String escape(String text) {
        return text == null ? "" : HtmlUtils.htmlEscape(text);
    }
}
