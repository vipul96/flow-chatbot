package com.chatbot.flow.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LocalizationService {

    private final ObjectMapper objectMapper;

    public LocalizationService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String resolve(Object value, String language) {
        if (value == null) {
            return "";
        }
        if (value instanceof String text) {
            Map<String, String> localized = tryParseLocalizedJson(text);
            if (localized != null) {
                return pick(localized, language);
            }
            return text;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, String> localized = new LinkedHashMap<>();
            map.forEach((key, entry) -> localized.put(String.valueOf(key), String.valueOf(entry)));
            return pick(localized, language);
        }
        return String.valueOf(value);
    }

    public List<String> allLocalizedValues(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof String text) {
            Map<String, String> localized = tryParseLocalizedJson(text);
            if (localized != null) {
                return new ArrayList<>(localized.values());
            }
            return List.of(text);
        }
        if (value instanceof Map<?, ?> map) {
            return map.values().stream().map(String::valueOf).toList();
        }
        return List.of(String.valueOf(value));
    }

    public Map<String, List<String>> parseMultilingualPatterns(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            if (json.trim().startsWith("[")) {
                List<String> patterns = objectMapper.readValue(json, new TypeReference<List<String>>() {});
                return Map.of("en", patterns);
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, List<String>>>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    public boolean matchesAnyLocalizedValue(Object value, String message) {
        String normalizedMessage = normalizeForMatch(message);
        for (String candidate : allLocalizedValues(value)) {
            if (normalizeForMatch(candidate).equals(normalizedMessage)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAffirmative(String message, String language) {
        String normalized = normalizeForMatch(message);
        return normalized.equals("yes")
                || normalized.equals("y")
                || normalized.equals("1")
                || normalized.equals("haan")
                || normalized.equals("ha")
                || normalized.equals("हाँ")
                || normalized.equals("हां")
                || normalized.equals("जी")
                || normalized.equals("ஆம்")
                || normalized.equals("aam");
    }

    public boolean isNegative(String message, String language) {
        String normalized = normalizeForMatch(message);
        return normalized.equals("no")
                || normalized.equals("n")
                || normalized.equals("2")
                || normalized.equals("nahin")
                || normalized.equals("nahi")
                || normalized.equals("नहीं")
                || normalized.equals("नही")
                || normalized.equals("இல்லை")
                || normalized.equals("illai");
    }

    public String fallbackMessage(String language, String en, String hi, String ta) {
        return switch (language) {
            case "hi" -> hi;
            case "ta" -> ta;
            default -> en;
        };
    }

    private Map<String, String> tryParseLocalizedJson(String text) {
        if (!text.trim().startsWith("{")) {
            return null;
        }
        try {
            return objectMapper.readValue(text, new TypeReference<Map<String, String>>() {});
        } catch (Exception ex) {
            return null;
        }
    }

    private String pick(Map<String, String> localized, String language) {
        if (localized.containsKey(language)) {
            return localized.get(language);
        }
        if (localized.containsKey("en")) {
            return localized.get("en");
        }
        Collection<String> values = localized.values();
        return values.isEmpty() ? "" : values.iterator().next();
    }

    private String normalizeForMatch(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
