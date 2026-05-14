package com.oyko.auth.infrastructure;

import com.oyko.auth.domain.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "oyko.email.provider", havingValue = "log", matchIfMissing = true)
public class LogEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(LogEmailService.class);

    @Override
    public void sendVerificationEmail(String to, String firstName, String verificationUrl) {
        log.info("=== EMAIL VERIFICATION ===");
        log.info("To: {}", to);
        log.info("URL: {}", verificationUrl);
        log.info("==========================");
    }
}
