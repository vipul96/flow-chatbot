package com.chatbot.flow.engine;

import com.chatbot.flow.action.FlowActionRegistry;
import com.chatbot.flow.domain.entity.FlowDefinition;
import com.chatbot.flow.domain.entity.FlowNode;
import com.chatbot.flow.domain.entity.FlowTransition;
import com.chatbot.flow.domain.enums.MessageDirection;
import com.chatbot.flow.domain.enums.NodeType;
import com.chatbot.flow.domain.enums.TriggerType;
import com.chatbot.flow.dto.ChatOption;
import com.chatbot.flow.dto.ChatResponse;
import com.chatbot.flow.model.ChatSession;
import com.chatbot.flow.model.NodeConfig;
import com.chatbot.flow.domain.enums.AnalyticsEventType;
import com.chatbot.flow.service.AnalyticsService;
import com.chatbot.flow.service.ChatLogService;
import com.chatbot.flow.service.FlowRegistry;
import com.chatbot.flow.service.InputValidator;
import com.chatbot.flow.service.LanguageDetector;
import com.chatbot.flow.service.LocalizationService;
import com.chatbot.flow.service.SessionService;
import com.chatbot.flow.service.TemplateRenderer;
import com.chatbot.flow.model.IntentMatch;
import com.chatbot.flow.service.FeedbackService;
import com.chatbot.flow.service.IntentMatcherService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class FlowEngine {

    private static final String MAIN_FLOW = "MAIN_MENU";
    private static final String WRAP_UP_FLOW = "SESSION_WRAP_UP";
    private static final String MAIN_WELCOME_NODE = "MAIN_WELCOME";
    private static final String SESSION_END_NODE = "SESSION_END";

    private final SessionService sessionService;
    private final FlowRegistry flowRegistry;
    private final FlowActionRegistry actionRegistry;
    private final InputValidator inputValidator;
    private final TemplateRenderer templateRenderer;
    private final ChatLogService chatLogService;
    private final AnalyticsService analyticsService;
    private final IntentMatcherService intentMatcherService;
    private final LanguageDetector languageDetector;
    private final LocalizationService localizationService;
    private final FeedbackService feedbackService;
    private final ObjectMapper objectMapper;

    public FlowEngine(
            SessionService sessionService,
            FlowRegistry flowRegistry,
            FlowActionRegistry actionRegistry,
            InputValidator inputValidator,
            TemplateRenderer templateRenderer,
            ChatLogService chatLogService,
            AnalyticsService analyticsService,
            IntentMatcherService intentMatcherService,
            LanguageDetector languageDetector,
            LocalizationService localizationService,
            FeedbackService feedbackService,
            ObjectMapper objectMapper) {
        this.sessionService = sessionService;
        this.flowRegistry = flowRegistry;
        this.actionRegistry = actionRegistry;
        this.inputValidator = inputValidator;
        this.templateRenderer = templateRenderer;
        this.chatLogService = chatLogService;
        this.analyticsService = analyticsService;
        this.intentMatcherService = intentMatcherService;
        this.languageDetector = languageDetector;
        this.localizationService = localizationService;
        this.feedbackService = feedbackService;
        this.objectMapper = objectMapper;
    }

    public ChatResponse handleMessage(String sessionId, String message, String requestedLanguage) {
        ChatSession session;
        boolean isNewSession = sessionId == null || sessionId.isBlank();

        if (isNewSession) {
            FlowDefinition mainFlow = flowRegistry.getFlow(MAIN_FLOW);
            session = sessionService.createSession(mainFlow.getCode(), mainFlow.getVersion(), mainFlow.getRootNodeCode());
        } else {
            session = sessionService.require(sessionId);
        }

        String language = resolveLanguage(session, message, requestedLanguage);
        session.getContext().put("language", language);

        if (isNewSession) {
            analyticsService.record(
                    session.getSessionId(),
                    AnalyticsEventType.SESSION_STARTED,
                    MAIN_FLOW,
                    null,
                    MAIN_FLOW,
                    language);
        }

        FlowNode currentNode = flowRegistry.getNode(session.getFlowCode(), session.getCurrentNodeCode());
        IntentMatch detectedIntent = null;
        boolean fallbackToMain = false;

        if (message != null && !message.isBlank()) {
            chatLogService.log(session.getSessionId(), MessageDirection.INBOUND, message, currentNode);

            if (intentMatcherService.canDetectIntent(session.getFlowCode(), session.getCurrentNodeCode())) {
                detectedIntent = intentMatcherService.match(message, language).orElse(null);
                if (detectedIntent != null) {
                    applyIntent(session, detectedIntent);
                    analyticsService.record(
                            session.getSessionId(),
                            AnalyticsEventType.INTENT_MATCHED,
                            detectedIntent.getCode(),
                            truncate(message),
                            session.getFlowCode(),
                            language);
                    currentNode = flowRegistry.getNode(session.getFlowCode(), session.getCurrentNodeCode());
                }
            }

            if (detectedIntent == null) {
                if (!isNewSession || !languageDetector.isGreeting(message)) {
                    ProcessResult result = processInput(session, currentNode, message, language);
                    if (!result.advanced()) {
                        if (intentMatcherService.shouldFallbackToMainMenu(
                                session.getFlowCode(), session.getCurrentNodeCode())) {
                            analyticsService.record(
                                    session.getSessionId(),
                                    AnalyticsEventType.UNKNOWN_INTENT,
                                    truncate(message),
                                    message,
                                    session.getFlowCode(),
                                    language);
                            returnToMainMenu(session);
                            currentNode = flowRegistry.getNode(MAIN_FLOW, MAIN_WELCOME_NODE);
                            fallbackToMain = true;
                        } else {
                            sessionService.save(session);
                            return buildResponse(session, currentNode, result.errorMessage(), null, language, false);
                        }
                    } else {
                        currentNode = flowRegistry.getNode(session.getFlowCode(), session.getCurrentNodeCode());
                    }
                }
            }
        }

        currentNode = autoAdvance(session);
        sessionService.save(session);
        chatLogService.log(session.getSessionId(), MessageDirection.OUTBOUND, renderMessage(currentNode, session.getContext(), language), currentNode);
        String infoMessage = fallbackToMain ? unknownIntentFallbackMessage(language) : null;
        return buildResponse(session, currentNode, infoMessage, detectedIntent, language, fallbackToMain);
    }

    private String resolveLanguage(ChatSession session, String message, String requestedLanguage) {
        if (requestedLanguage != null && !requestedLanguage.isBlank()) {
            return requestedLanguage;
        }
        if (message == null || message.isBlank()) {
            Object existing = session.getContext().get("language");
            return existing == null ? "en" : String.valueOf(existing);
        }
        String detected = languageDetector.detect(message);
        Object existing = session.getContext().get("language");
        if (existing == null || languageDetector.hasStrongScriptSignal(message)) {
            return detected;
        }
        return String.valueOf(existing);
    }

    private void applyIntent(ChatSession session, IntentMatch intent) {
        FlowDefinition flow = flowRegistry.getFlow(intent.getTargetFlowCode());
        session.setFlowCode(flow.getCode());
        session.setFlowVersion(flow.getVersion());
        session.setCurrentNodeCode(
                intent.getTargetNodeCode() != null && !intent.getTargetNodeCode().isBlank()
                        ? intent.getTargetNodeCode()
                        : flow.getRootNodeCode());
        session.getContext().put("detectedIntent", intent.getCode());
        session.getContext().put("detectedIntentName", intent.getName());
        if (intent.getAckMessage() != null) {
            session.getContext().put("intentAcknowledgement", intent.getAckMessage());
        }
    }

    private ProcessResult processInput(ChatSession session, FlowNode node, String message, String language) {
        NodeConfig config = parseConfig(node.getConfig());

        return switch (node.getType()) {
            case MENU -> processMenu(session, node, config, message, language);
            case INPUT -> processInputNode(session, node, config, message, language);
            case CONFIRM -> processConfirm(session, node, config, message, language);
            case ACTION, BRANCH, MESSAGE, END, SWITCH_FLOW ->
                    new ProcessResult(false, localizationService.fallbackMessage(
                            language,
                            "Please wait for the bot prompt.",
                            "कृपया बॉट के प्रॉम्प्ट की प्रतीक्षा करें।",
                            "தயவுசெய்து பாட் அடுத்த கேள்விக்காக காத்திருக்கவும்."));
        };
    }

    private ProcessResult processMenu(ChatSession session, FlowNode node, NodeConfig config, String message, String language) {
        String normalized = message.trim().toLowerCase(Locale.ROOT);

        if ("SELECT_POLICY".equals(node.getCode())) {
            List<String> policies = asStringList(session.getContext().get("policies"));
            List<String> displayOptions = asStringList(session.getContext().get("policyDisplayOptions"));

            if (policies.isEmpty()) {
                return new ProcessResult(false, localizationService.fallbackMessage(
                        language,
                        "No policies found for this mobile number.",
                        "इस मोबाइल नंबर से कोई पॉलिसी नहीं मिली।",
                        "இந்த மொபைல் எண்ணுடன் பாலிசிகள் எதுவும் இல்லை."));
            }
            for (int i = 0; i < policies.size(); i++) {
                String policy = policies.get(i);
                String display = displayOptions.size() > i ? displayOptions.get(i) : policy;
                String optionNum = String.valueOf(i + 1);
                if (normalized.equals(optionNum)
                        || normalized.equalsIgnoreCase(policy)
                        || display.toLowerCase(Locale.ROOT).contains(normalized)) {
                    contextPut(session, "selectedPolicy", policy);
                    recordMenuSelection(session, node.getCode(), policy, language);
                    return advance(session, node, TriggerType.OPTION, "SELECTED");
                }
            }
            return new ProcessResult(false, localizationService.fallbackMessage(
                    language,
                    "Please select a valid policy number.",
                    "कृपया एक मान्य पॉलिसी नंबर चुनें।",
                    "சரியான பாலிசி எண்ணைத் தேர்ந்தெடுக்கவும்."));
        }

        List<NodeConfig.MenuOption> options = config.getOptions();
        for (int i = 0; i < options.size(); i++) {
            NodeConfig.MenuOption option = options.get(i);
            String optionNum = String.valueOf(i + 1);
            if (normalized.equals(option.getId().toLowerCase(Locale.ROOT))
                    || normalized.equals(optionNum)
                    || localizationService.matchesAnyLocalizedValue(option.getLabel(), message)) {
                if ("RATING_PROMPT".equals(node.getCode())) {
                    contextPut(session, "sessionRating", option.getId().replace("RATING_", ""));
                }
                contextPut(session, "lastSelection", option.getId());
                recordMenuSelection(session, node.getCode(), option.getId(), language);
                return advance(session, node, TriggerType.OPTION, option.getId());
            }
        }
        String retryMessage = localizationService.resolve(config.getRetryMessage(), language);
        return new ProcessResult(false, retryMessage.isBlank()
                ? localizationService.fallbackMessage(language, "Please select a valid option.", "कृपया एक मान्य विकल्प चुनें।", "சரியான விருப்பத்தைத் தேர்ந்தெடுக்கவும்.")
                : retryMessage);
    }

    private ProcessResult processInputNode(ChatSession session, FlowNode node, NodeConfig config, String message, String language) {
        InputValidator.ValidationResult validation = inputValidator.validate(config.getInputType(), message, session.getContext(), language);
        if (!validation.valid()) {
            return new ProcessResult(false, validation.errorMessage());
        }

        String contextKey = config.getContextKey();
        if ("enteredOtp".equals(contextKey)) {
            session.getContext().put("enteredOtp", validation.value());
        } else {
            contextPut(session, contextKey, validation.value());
        }

        if ("mobileNumber".equals(contextKey)) {
            session.getContext().put("channelMobile", validation.value());
            session.getContext().put("mobileNumber", validation.value());
            session.getContext().put("confirmedMobile", validation.value());
        }

        return advance(session, node, TriggerType.INPUT_VALID, null);
    }

    private ProcessResult processConfirm(ChatSession session, FlowNode node, NodeConfig config, String message, String language) {
        boolean yes = localizationService.isAffirmative(message, language);
        boolean no = localizationService.isNegative(message, language);

        if (!yes && !no) {
            return new ProcessResult(false, localizationService.fallbackMessage(
                    language,
                    "Please reply Yes or No.",
                    "कृपया हाँ या नहीं में उत्तर दें।",
                    "தயவுசெய்து ஆம் அல்லது இல்லை என்று பதிலளிக்கவும்."));
        }

        if (config.getContextKey() != null) {
            contextPut(session, config.getContextKey(), yes);
        }

        if ("CONFIRM_REGISTERED".equals(node.getCode()) && yes) {
            Object mobile = session.getContext().get("mobileNumber");
            if (mobile == null) {
                mobile = session.getContext().get("channelMobile");
            }
            if (mobile != null) {
                contextPut(session, "confirmedMobile", String.valueOf(mobile));
            }
        }

        TriggerType trigger = yes ? TriggerType.CONFIRM_YES : TriggerType.CONFIRM_NO;
        return advance(session, node, trigger, null);
    }

    private ProcessResult advance(ChatSession session, FlowNode fromNode, TriggerType triggerType, String triggerValue) {
        Optional<FlowTransition> transition = flowRegistry.findTransition(
                session.getFlowCode(), fromNode.getCode(), triggerType, triggerValue);

        if (transition.isEmpty()) {
            return new ProcessResult(false, "Unable to process your request. Please try again.");
        }

        session.setCurrentNodeCode(transition.get().getToNodeCode());
        return new ProcessResult(true, null);
    }

    private FlowNode autoAdvance(ChatSession session) {
        int guard = 0;
        while (guard++ < 20) {
            FlowNode node = flowRegistry.getNode(session.getFlowCode(), session.getCurrentNodeCode());
            NodeConfig config = parseConfig(node.getConfig());

            switch (node.getType()) {
                case ACTION -> {
                    actionRegistry.execute(config.getActionKey(), session.getContext());
                    boolean success = Boolean.TRUE.equals(session.getContext().get("lastActionSuccess"));
                    TriggerType trigger = success ? TriggerType.ACTION_SUCCESS : TriggerType.ACTION_FAILURE;
                    Optional<FlowTransition> transition = flowRegistry.findTransition(
                            session.getFlowCode(), node.getCode(), trigger, null);
                    if (transition.isEmpty()) {
                        return node;
                    }
                    session.setCurrentNodeCode(transition.get().getToNodeCode());
                }
                case BRANCH -> {
                    boolean condition = Boolean.TRUE.equals(session.getContext().get(config.getConditionKey()));
                    TriggerType trigger = condition ? TriggerType.CONDITION_TRUE : TriggerType.CONDITION_FALSE;
                    FlowTransition transition = flowRegistry.findTransition(
                                    session.getFlowCode(), node.getCode(), trigger, null)
                            .orElseThrow(() -> new IllegalStateException("Missing branch transition for " + node.getCode()));
                    session.setCurrentNodeCode(transition.getToNodeCode());
                }
                case MESSAGE -> {
                    FlowTransition transition = flowRegistry.findTransition(
                                    session.getFlowCode(), node.getCode(), TriggerType.AUTO, null)
                            .orElseThrow(() -> new IllegalStateException("Missing auto transition for " + node.getCode()));
                    session.setCurrentNodeCode(transition.getToNodeCode());
                }
                case SWITCH_FLOW -> {
                    String targetFlow = config.getSwitchFlowCode();
                    FlowDefinition flow = flowRegistry.getFlow(targetFlow);
                    if (MAIN_FLOW.equals(targetFlow)) {
                        preserveLanguageAndResetContext(session);
                    }
                    session.setFlowCode(flow.getCode());
                    session.setFlowVersion(flow.getVersion());
                    session.setCurrentNodeCode(flow.getRootNodeCode());
                    session.setStatus("ACTIVE");
                }
                case END -> {
                    if (SESSION_END_NODE.equals(node.getCode())) {
                        Object rating = session.getContext().get("sessionRating");
                        if (rating != null) {
                            String ratingValue = String.valueOf(rating);
                            feedbackService.saveRating(session.getSessionId(), ratingValue);
                            analyticsService.record(
                                    session.getSessionId(),
                                    AnalyticsEventType.RATING,
                                    "session_rating",
                                    ratingValue,
                                    WRAP_UP_FLOW,
                                    String.valueOf(session.getContext().getOrDefault("language", "en")));
                        }
                        session.setStatus("COMPLETED");
                        return node;
                    }
                    String language = String.valueOf(session.getContext().getOrDefault("language", "en"));
                    String endMessage = templateRenderer.render(
                            localizationService.resolve(node.getMessageTemplate(), language),
                            session.getContext());
                    session.getContext().put("completionMessage", endMessage);
                    String completedFlow = session.getFlowCode();
                    analyticsService.record(
                            session.getSessionId(),
                            AnalyticsEventType.FLOW_COMPLETED,
                            completedFlow,
                            node.getCode(),
                            completedFlow,
                            language);
                    switchToWrapUp(session);
                }
                default -> {
                    return node;
                }
            }
        }
        throw new IllegalStateException("Flow exceeded max auto-advance steps");
    }

    private ChatResponse buildResponse(
            ChatSession session,
            FlowNode node,
            String errorMessage,
            IntentMatch detectedIntent,
            String language,
            boolean fallbackToMain) {
        ChatResponse response = new ChatResponse();
        response.setSessionId(session.getSessionId());
        response.setFlowCode(session.getFlowCode());
        response.setNodeCode(node.getCode());
        response.setLanguage(language);
        response.setFallbackToMain(fallbackToMain);
        response.setCompleted(SESSION_END_NODE.equals(node.getCode()));

        String rendered = renderMessage(node, session.getContext(), language);
        StringBuilder messageBuilder = new StringBuilder();

        Object completion = session.getContext().get("completionMessage");
        if (completion != null && "CONTINUE_PROMPT".equals(node.getCode())) {
            messageBuilder.append(completion).append("\n\n");
            session.getContext().remove("completionMessage");
        }

        if (detectedIntent != null) {
            response.setDetectedIntent(detectedIntent.getCode());
            if (detectedIntent.getAckMessage() != null && !detectedIntent.getAckMessage().isBlank()) {
                response.setIntentAcknowledgement(detectedIntent.getAckMessage());
                messageBuilder.append(detectedIntent.getAckMessage()).append("\n\n");
            }
        } else if (session.getContext().get("detectedIntent") != null) {
            response.setDetectedIntent((String) session.getContext().get("detectedIntent"));
            Object ack = session.getContext().get("intentAcknowledgement");
            if (ack != null) {
                response.setIntentAcknowledgement(String.valueOf(ack));
            }
        }

        if (errorMessage != null) {
            messageBuilder.append(errorMessage).append("\n\n");
        }
        messageBuilder.append(rendered);
        response.setMessage(messageBuilder.toString().trim());

        NodeConfig config = parseConfig(node.getConfig());
        if ("SELECT_POLICY".equals(node.getCode())) {
            response.setOptions(buildPolicyOptions(session.getContext()));
        } else if (node.getType() == NodeType.MENU && config.getOptions() != null && !config.getOptions().isEmpty()) {
            List<ChatOption> options = new ArrayList<>();
            for (NodeConfig.MenuOption option : config.getOptions()) {
                options.add(new ChatOption(option.getId(), localizationService.resolve(option.getLabel(), language)));
            }
            response.setOptions(options);
        }

        response.setExpectsInput(!response.isCompleted() && node.getType() != NodeType.MESSAGE);
        if (SESSION_END_NODE.equals(node.getCode()) && session.getContext().containsKey("documentUrl")) {
            String documentLabel = localizationService.fallbackMessage(language, "Document:", "दस्तावेज़:", "ஆவணம்:");
            response.setMessage(response.getMessage() + "\n" + documentLabel + " " + session.getContext().get("documentUrl"));
        }
        return response;
    }

    private String renderMessage(FlowNode node, Map<String, Object> context, String language) {
        String template = localizationService.resolve(node.getMessageTemplate(), language);

        if ("SELECT_POLICY".equals(node.getCode())) {
            List<String> policies = asStringList(context.get("policies"));
            List<String> displayOptions = asStringList(context.get("policyDisplayOptions"));
            StringBuilder sb = new StringBuilder(templateRenderer.render(template, context));
            if (!policies.isEmpty()) {
                sb.append("\n");
                for (int i = 0; i < policies.size(); i++) {
                    String label = displayOptions.size() > i ? displayOptions.get(i) : policies.get(i);
                    sb.append(i + 1).append(". ").append(label).append("\n");
                }
            }
            return sb.toString().trim();
        }

        if (node.getType() == NodeType.MENU) {
            NodeConfig config = parseConfig(node.getConfig());
            StringBuilder sb = new StringBuilder(templateRenderer.render(template, context));
            if (config.getOptions() != null && !config.getOptions().isEmpty()) {
                sb.append("\n");
                for (int i = 0; i < config.getOptions().size(); i++) {
                    NodeConfig.MenuOption option = config.getOptions().get(i);
                    sb.append(i + 1).append(". ").append(localizationService.resolve(option.getLabel(), language)).append("\n");
                }
            }
            return sb.toString().trim();
        }
        return templateRenderer.render(template, context);
    }

    private List<ChatOption> buildPolicyOptions(Map<String, Object> context) {
        List<String> policies = asStringList(context.get("policies"));
        List<String> displayOptions = asStringList(context.get("policyDisplayOptions"));
        List<ChatOption> options = new ArrayList<>();
        for (int i = 0; i < policies.size(); i++) {
            String label = displayOptions.size() > i ? displayOptions.get(i) : policies.get(i);
            options.add(new ChatOption(policies.get(i), label));
        }
        return options;
    }

    private List<String> asStringList(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }
        return List.of(String.valueOf(value));
    }

    private void returnToMainMenu(ChatSession session) {
        preserveLanguageAndResetContext(session);
        FlowDefinition main = flowRegistry.getFlow(MAIN_FLOW);
        session.setFlowCode(main.getCode());
        session.setFlowVersion(main.getVersion());
        session.setCurrentNodeCode(main.getRootNodeCode());
        session.setStatus("ACTIVE");
    }

    private void switchToWrapUp(ChatSession session) {
        FlowDefinition wrapUp = flowRegistry.getFlow(WRAP_UP_FLOW);
        session.setFlowCode(wrapUp.getCode());
        session.setFlowVersion(wrapUp.getVersion());
        session.setCurrentNodeCode(wrapUp.getRootNodeCode());
        session.setStatus("ACTIVE");
    }

    private void preserveLanguageAndResetContext(ChatSession session) {
        String language = (String) session.getContext().get("language");
        session.getContext().clear();
        if (language != null) {
            session.getContext().put("language", language);
        }
    }

    private String unknownIntentFallbackMessage(String language) {
        return localizationService.fallbackMessage(
                language,
                "I'm not sure I can help with that. Here are the services I can assist you with:",
                "मुझे समझ नहीं आया। मैं इन सेवाओं में आपकी मदद कर सकता हूँ:",
                "எனக்கு புரியவில்லை. நான் இந்த சேவைகளில் உதவ முடியும்:");
    }

    private void contextPut(ChatSession session, String key, Object value) {
        if (key != null) {
            session.getContext().put(key, value);
        }
    }

    private void recordMenuSelection(ChatSession session, String nodeCode, String optionId, String language) {
        analyticsService.record(
                session.getSessionId(),
                AnalyticsEventType.MENU_SELECTION,
                nodeCode + ":" + optionId,
                optionId,
                session.getFlowCode(),
                language);
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= 200 ? trimmed : trimmed.substring(0, 200);
    }

    private NodeConfig parseConfig(String json) {
        if (json == null || json.isBlank()) {
            return new NodeConfig();
        }
        try {
            return objectMapper.readValue(json, NodeConfig.class);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid node config json", e);
        }
    }

    private record ProcessResult(boolean advanced, String errorMessage) {
    }
}
