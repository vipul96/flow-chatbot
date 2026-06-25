package com.chatbot.flow.service;

import com.chatbot.flow.domain.enums.LanguageCode;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class LanguageDetector {

    public String detect(String message) {
        if (message == null || message.isBlank()) {
            return LanguageCode.EN.getCode();
        }

        boolean hasDevanagari = false;
        boolean hasTamil = false;
        for (char character : message.toCharArray()) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(character);
            if (block == Character.UnicodeBlock.DEVANAGARI) {
                hasDevanagari = true;
            } else if (block == Character.UnicodeBlock.TAMIL) {
                hasTamil = true;
            }
        }

        if (hasDevanagari) {
            return LanguageCode.HI.getCode();
        }
        if (hasTamil) {
            return LanguageCode.TA.getCode();
        }
        return LanguageCode.EN.getCode();
    }

    public boolean hasStrongScriptSignal(String message) {
        if (message == null || message.isBlank()) {
            return false;
        }
        for (char character : message.toCharArray()) {
            Character.UnicodeBlock block = Character.UnicodeBlock.of(character);
            if (block == Character.UnicodeBlock.DEVANAGARI || block == Character.UnicodeBlock.TAMIL) {
                return true;
            }
        }
        return false;
    }

    public boolean isGreeting(String message) {
        String normalized = message.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("hi")
                || normalized.equals("hello")
                || normalized.equals("hey")
                || normalized.equals("namaste")
                || normalized.equals("vanakkam")
                || normalized.contains("नमस्ते")
                || normalized.contains("नमस्कार")
                || normalized.contains("வணக்கம்");
    }
}
