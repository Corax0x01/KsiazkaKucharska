package szymanski.jakub.backend.email.services;

import szymanski.jakub.backend.email.EmailTemplateName;
import szymanski.jakub.backend.email.exceptions.EmailDeliveryException;

public interface EmailService {
    /**
     * Sends email.
     *
     * @param to                    email receiver
     * @param username              email sender
     * @param emailTemplate         {@link EmailTemplateName name} of email template to send
     * @param confirmationUrl       URL for confirming account (optional)
     * @param activationCode        code for account activation
     * @param subject               email subject
     * @throws EmailDeliveryException when sending an email fails
     */
    void sendEmail(
            String to,
            String username,
            EmailTemplateName emailTemplate,
            String confirmationUrl,
            String activationCode,
            String subject);
}
