package com.expensetracker.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    @Value("${app.sms.enabled:false}")
    private boolean smsEnabled;

    public void send(String phone, String message) {
        if (phone == null || phone.isBlank()) {
            return;
        }
        if (!smsEnabled) {
            log.info("[SMS-DEMO] To: {} | Message: {}", phone, message);
            return;
        }
        log.info("SMS would be sent via Twilio to {} (configure TWILIO_* env vars)", phone);
    }
}
