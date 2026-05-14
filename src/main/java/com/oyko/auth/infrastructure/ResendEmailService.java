package com.oyko.auth.infrastructure;

import com.oyko.auth.domain.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "oyko.email.provider", havingValue = "resend")
public class ResendEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);

    private final RestClient restClient;
    private final String fromEmail;

    public ResendEmailService(@Value("${oyko.email.resend-api-key}") String apiKey,
                               @Value("${oyko.email.from:noreply@oyko.space}") String fromEmail) {
        this.fromEmail = fromEmail;
        this.restClient = RestClient.builder()
            .baseUrl("https://api.resend.com")
            .defaultHeader("Authorization", "Bearer " + apiKey)
            .build();
    }

    @Override
    public void sendVerificationEmail(String to, String firstName, String verificationUrl) {
        String displayName = firstName != null && !firstName.isBlank() ? firstName : to.split("@")[0];
        String html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background-color: #f4f4f5; margin: 0; padding: 40px 20px;">
              <div style="max-width: 480px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; padding: 40px; box-shadow: 0 1px 3px rgba(0,0,0,0.1);">
                <div style="text-align: center; margin-bottom: 32px;">
                  <svg viewBox="0 0 40 48" fill="none" width="40" height="48" style="display: inline-block;">
                    <path d="m27.6627 4h-15.3253l-12.3374 12.3373v15.3253l12.3374 12.3374h15.3253l12.3373-12.3374v-15.3253zm-13.2049 27.8554-7.90357-7.9036 7.90357-7.9036c2.988-2.988 7.9037-2.988 10.8916 0l7.9036 7.9036-7.9036 7.9036c-2.9879 2.988-7.8072 2.988-10.8916 0z" fill="#18181B"/>
                  </svg>
                  <h1 style="margin: 16px 0 0; font-size: 24px; color: #18181b; font-weight: 600;">Oyko</h1>
                </div>
                <h2 style="font-size: 20px; color: #18181b; margin: 0 0 16px;">Bienvenue %s !</h2>
                <p style="color: #52525b; font-size: 16px; line-height: 1.6; margin: 0 0 24px;">
                  Merci de vous être inscrit sur Oyko. Pour activer votre compte et commencer à gérer vos finances, confirmez votre adresse email.
                </p>
                <a href="%s"
                   style="display: block; background-color: #18181B; color: #BEFF00; text-decoration: none; padding: 14px 24px; border-radius: 8px; font-weight: 600; text-align: center; margin-bottom: 24px;">
                  Confirmer mon email
                </a>
                <p style="color: #a1a1aa; font-size: 13px; line-height: 1.5; margin: 0 0 8px;">Ce lien expire dans 24 heures.</p>
                <p style="color: #a1a1aa; font-size: 12px; margin: 0;">Si vous n'avez pas créé de compte sur Oyko, ignorez cet email.</p>
              </div>
              <p style="text-align: center; color: #a1a1aa; font-size: 12px; margin-top: 24px;">&copy; 2026 Oyko &middot; Fait en France</p>
            </body>
            </html>
            """.formatted(displayName, verificationUrl);

        String body = """
            {
                "from": "%s",
                "to": ["%s"],
                "subject": "Oyko - Confirmez votre email",
                "html": %s
            }
            """.formatted(fromEmail, to, escapeJson(html));

        try {
            restClient.post()
                .uri("/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
            log.info("Verification email sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send verification email to {}: {}", to, e.getMessage());
        }
    }

    private String escapeJson(String value) {
        return "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            + "\"";
    }
}
