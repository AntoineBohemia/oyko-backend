package com.oyko.auth.domain.service;

public interface EmailService {

    void sendVerificationEmail(String to, String firstName, String verificationUrl);
}
