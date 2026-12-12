package com.rentflow.infrastructure.mail;

import com.rentflow.common.port.EmailNotificationPort;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmtpEmailNotificationAdapter implements EmailNotificationPort {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:no-reply@rentflow.vn}")
    private String fromAddress;

    @Override
    public void sendEmail(String to, String subject, String htmlBody, List<EmailAttachment> attachments) {
        if (to == null || to.isBlank()) {
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            boolean hasAttachments = attachments != null && !attachments.isEmpty();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    hasAttachments,
                    StandardCharsets.UTF_8.name()
            );
            helper.setFrom(fromAddress);
            helper.setTo(to.trim());
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            if (hasAttachments) {
                for (EmailAttachment attachment : attachments) {
                    if (attachment.content() != null && attachment.content().length > 0) {
                        helper.addAttachment(
                                attachment.fileName(),
                                new ByteArrayResource(attachment.content()),
                                attachment.contentType()
                        );
                    }
                }
            }

            mailSender.send(message);
            log.info("Sent email '{}' to {}", subject, to);
        } catch (Exception ex) {
            log.warn("Failed to send email '{}' to {}: {}", subject, to, ex.getMessage());
        }
    }
}
