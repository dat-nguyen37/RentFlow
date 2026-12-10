package com.rentflow.common.port;

import java.util.List;

public interface EmailNotificationPort {

    void sendEmail(String to, String subject, String htmlBody, List<EmailAttachment> attachments);

    record EmailAttachment(String fileName, byte[] content, String contentType) {}
}
