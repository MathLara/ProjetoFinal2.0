package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.event.PedidoStatusAlteradoEvent;
import br.edu.utfpr.pb.pw44s.server.event.UsuarioAtivadoEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NotificacaoListener {

    private final EmailService emailService;
    private final String clientUrl;

    public NotificacaoListener(EmailService emailService, @Value("${app.client-url}") String clientUrl) {
        this.emailService = emailService;
        this.clientUrl = clientUrl;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onStatusAlterado(PedidoStatusAlteradoEvent event) {
        emailService.send(event.clienteEmail(), EmailTemplates.assuntoPedido(event),
                EmailTemplates.pedido(event, clientUrl));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onUsuarioAtivado(UsuarioAtivadoEvent event) {
        emailService.send(event.email(), EmailTemplates.assuntoAtivacao(),
                EmailTemplates.ativacao(event, clientUrl));
    }
}
