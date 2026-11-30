package br.edu.utfpr.pb.pw44s.server.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import static br.edu.utfpr.pb.pw44s.server.util.AuditLog.AUDIT;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailService(JavaMailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public boolean send(String to, String subject, String html) {
        if (to == null || to.isBlank()) {
            AUDIT.warn("EMAIL não enviado: destinatário ausente. assunto='{}'", subject);
            return false;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            AUDIT.info("EMAIL enviado para={} assunto='{}'", to, subject);
            return true;
        } catch (Exception e) {
            AUDIT.error("EMAIL falhou para={} assunto='{}' erro={}", to, subject, e.getMessage());
            return false;
        }
    }
}
