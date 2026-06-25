package com.chatbot.flow.service;

import com.chatbot.flow.domain.entity.IntentDefinition;
import com.chatbot.flow.model.IntentMatch;
import com.chatbot.flow.repository.IntentDefinitionRepository;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class IntentMatcherService {

    private final IntentDefinitionRepository intentDefinitionRepository;
    private final LocalizationService localizationService;
    private List<IntentDefinition> intents = List.of();

    public IntentMatcherService(
            IntentDefinitionRepository intentDefinitionRepository,
            LocalizationService localizationService) {
        this.intentDefinitionRepository = intentDefinitionRepository;
        this.localizationService = localizationService;
    }

    @PostConstruct
    public void loadIntents() {
        intents = intentDefinitionRepository.findByActiveTrueOrderByPriorityDesc();
    }

    public boolean canDetectIntent(String flowCode, String nodeCode) {
        return shouldFallbackToMainMenu(flowCode, nodeCode);
    }

    public boolean shouldFallbackToMainMenu(String flowCode, String nodeCode) {
        return "MAIN_MENU".equals(flowCode) && "MAIN_WELCOME".equals(nodeCode)
                || "REQUEST_DOCUMENTS".equals(flowCode) && "DOC_TYPE_MENU".equals(nodeCode);
    }

    public Optional<IntentMatch> match(String message, String language) {
        if (message == null || message.isBlank()) {
            return Optional.empty();
        }

        IntentMatch bestMatch = null;
        for (IntentDefinition intent : intents) {
            Map<String, List<String>> patternsByLanguage = localizationService.parseMultilingualPatterns(intent.getPatterns());
            List<String> preferredPatterns = new ArrayList<>();
            if (patternsByLanguage.containsKey(language)) {
                preferredPatterns.addAll(patternsByLanguage.get(language));
            }
            for (Map.Entry<String, List<String>> entry : patternsByLanguage.entrySet()) {
                if (!entry.getKey().equals(language)) {
                    preferredPatterns.addAll(entry.getValue());
                }
            }

            for (String pattern : preferredPatterns) {
                int score = scoreMatch(message, pattern, language);
                if (score <= 0) {
                    continue;
                }
                int totalScore = score + safePriority(intent.getPriority());
                if (bestMatch == null || totalScore > bestMatch.getScore()) {
                    bestMatch = new IntentMatch(
                            intent.getCode(),
                            intent.getName(),
                            intent.getTargetFlowCode(),
                            intent.getTargetNodeCode(),
                            localizationService.resolve(intent.getAckMessage(), language),
                            pattern,
                            totalScore);
                }
            }
        }
        return Optional.ofNullable(bestMatch);
    }

    private int scoreMatch(String message, String pattern, String language) {
        if ("en".equals(language)) {
            return scoreAsciiMatch(normalizeAscii(message), normalizeAscii(pattern));
        }
        return scoreUnicodeMatch(message, pattern);
    }

    private int scoreAsciiMatch(String message, String pattern) {
        if (pattern.isBlank()) {
            return 0;
        }
        if (message.contains(pattern)) {
            return pattern.length() * 2;
        }

        String[] tokens = pattern.split(" ");
        List<String> meaningfulTokens = new ArrayList<>();
        for (String token : tokens) {
            if (!token.isBlank() && token.length() > 2) {
                meaningfulTokens.add(token);
            }
        }
        if (meaningfulTokens.isEmpty()) {
            return 0;
        }

        int matchedTokens = 0;
        for (String token : meaningfulTokens) {
            if (message.contains(token)) {
                matchedTokens++;
            }
        }
        if (matchedTokens == meaningfulTokens.size()) {
            return meaningfulTokens.stream().mapToInt(String::length).sum();
        }
        return 0;
    }

    private int scoreUnicodeMatch(String message, String pattern) {
        String normalizedMessage = message.trim().toLowerCase(Locale.ROOT);
        String normalizedPattern = pattern.trim().toLowerCase(Locale.ROOT);
        if (normalizedPattern.isBlank()) {
            return 0;
        }
        if (normalizedMessage.contains(normalizedPattern)) {
            return normalizedPattern.length() * 2;
        }

        String[] tokens = normalizedPattern.split("\\s+");
        List<String> meaningfulTokens = new ArrayList<>();
        for (String token : tokens) {
            if (!token.isBlank()) {
                meaningfulTokens.add(token);
            }
        }
        if (meaningfulTokens.isEmpty()) {
            return 0;
        }

        int matchedTokens = 0;
        for (String token : meaningfulTokens) {
            if (normalizedMessage.contains(token)) {
                matchedTokens++;
            }
        }
        if (matchedTokens == meaningfulTokens.size()) {
            return meaningfulTokens.stream().mapToInt(String::length).sum();
        }
        return 0;
    }

    private String normalizeAscii(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private int safePriority(Integer priority) {
        return priority == null ? 0 : priority;
    }
}
