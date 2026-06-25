package com.chatbot.flow.service;

import com.chatbot.flow.domain.enums.InputType;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class InputValidator {

    private static final Pattern MOBILE = Pattern.compile("^[6-9]\\d{9}$");
    private static final Pattern OTP = Pattern.compile("^\\d{6}$");
    private static final Pattern DATE = Pattern.compile("^\\d{2}-\\d{2}-\\d{4}$");

    private final LocalizationService localizationService;

    public InputValidator(LocalizationService localizationService) {
        this.localizationService = localizationService;
    }

    public ValidationResult validate(InputType inputType, String value, Map<String, Object> context, String language) {
        if (value == null || value.isBlank()) {
            return ValidationResult.invalid(localizationService.fallbackMessage(
                    language, "Please enter a value.", "कृपया एक मान दर्ज करें।", "தயவுசெய்து ஒரு மதிப்பை உள்ளிடவும்."));
        }
        String trimmed = value.trim();

        return switch (inputType) {
            case MOBILE -> MOBILE.matcher(trimmed).matches()
                    ? ValidationResult.valid(trimmed)
                    : ValidationResult.invalid(localizationService.fallbackMessage(
                            language,
                            "Enter a valid 10-digit mobile number.",
                            "एक मान्य 10 अंकों का मोबाइल नंबर दर्ज करें।",
                            "சரியான 10 இலக்க மொபைல் எண்ணை உள்ளிடவும்."));
            case OTP -> OTP.matcher(trimmed).matches()
                    ? ValidationResult.valid(trimmed)
                    : ValidationResult.invalid(localizationService.fallbackMessage(
                            language,
                            "Enter a valid 6-digit OTP.",
                            "एक मान्य 6 अंकों का OTP दर्ज करें।",
                            "சரியான 6 இலக்க OTP ஐ உள்ளிடவும்."));
            case DATE -> DATE.matcher(trimmed).matches()
                    ? ValidationResult.valid(trimmed)
                    : ValidationResult.invalid(localizationService.fallbackMessage(
                            language,
                            "Enter date as DD-MM-YYYY.",
                            "तारीख DD-MM-YYYY प्रारूप में दर्ज करें।",
                            "தேதியை DD-MM-YYYY வடிவத்தில் உள்ளிடவும்."));
            case POLICY_NUMBER -> trimmed.length() >= 5
                    ? ValidationResult.valid(trimmed)
                    : ValidationResult.invalid(localizationService.fallbackMessage(
                            language,
                            "Enter a valid policy number.",
                            "एक मान्य पॉलिसी नंबर दर्ज करें।",
                            "சரியான பாலிசி எண்ணை உள்ளிடவும்."));
            case TEXT -> ValidationResult.valid(trimmed);
        };
    }

    public record ValidationResult(boolean valid, String value, String errorMessage) {
        static ValidationResult valid(String value) {
            return new ValidationResult(true, value, null);
        }

        static ValidationResult invalid(String error) {
            return new ValidationResult(false, null, error);
        }
    }
}
