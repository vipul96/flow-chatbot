package com.chatbot.flow.service.notification;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final String DEMO_OTP = "123456";

    private final Map<String, String> otpStore = new ConcurrentHashMap<>();

    public NotificationResult sendOtp(String mobileNumber, String email) {
        String destination = mobileNumber != null && !mobileNumber.isBlank() ? mobileNumber : email;
        if (destination == null || destination.isBlank()) {
            return NotificationResult.failure("No mobile or email available for OTP.");
        }

        String referenceId = "OTP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        otpStore.put(destination, DEMO_OTP);

        log.info("Demo OTP sent to {} | reference={} | otp={}", mask(destination), referenceId, DEMO_OTP);
        return NotificationResult.success("OTP sent successfully.", referenceId);
    }

    public boolean validateOtp(String mobileNumber, String email, String enteredOtp) {
        String destination = mobileNumber != null && !mobileNumber.isBlank() ? mobileNumber : email;
        if (destination == null || enteredOtp == null) {
            return false;
        }
        String expected = otpStore.getOrDefault(destination, DEMO_OTP);
        return expected.equals(enteredOtp.trim());
    }

    public NotificationResult sharePolicyOnWhatsApp(String mobileNumber, String policyNumber, String documentUrl) {
        if (mobileNumber == null || mobileNumber.isBlank()) {
            return NotificationResult.failure("Registered mobile number is required for WhatsApp sharing.");
        }
        String referenceId = "WA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info(
                "Demo WhatsApp share | mobile={} | policy={} | url={} | reference={}",
                mask(mobileNumber),
                policyNumber,
                documentUrl,
                referenceId);
        return NotificationResult.success("Policy document shared on WhatsApp.", referenceId);
    }

    public NotificationResult sharePolicyViaEmail(String email, String policyNumber, String documentUrl) {
        if (email == null || email.isBlank()) {
            return NotificationResult.failure("Email address is required.");
        }
        String referenceId = "EMAIL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("Demo email share | email={} | policy={} | reference={}", mask(email), policyNumber, referenceId);
        return NotificationResult.success("Policy document sent via email.", referenceId);
    }

    public String getDemoOtp() {
        return DEMO_OTP;
    }

    private String mask(String value) {
        if (value == null || value.length() < 4) {
            return "****";
        }
        if (value.contains("@")) {
            return value.charAt(0) + "***@" + value.substring(value.indexOf('@') + 1);
        }
        return value.substring(0, 2) + "******" + value.substring(value.length() - 2);
    }
}
