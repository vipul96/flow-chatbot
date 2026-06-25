package com.chatbot.flow.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Bot response for a chat turn")
public class ChatResponse {

    @Schema(description = "Session ID to send on follow-up requests")
    private String sessionId;

    @Schema(description = "Active flow code", example = "MAIN_MENU")
    private String flowCode;

    @Schema(description = "Current node/step in the flow", example = "MAIN_WELCOME")
    private String nodeCode;

    @Schema(description = "Bot message to display")
    private String message;

    @Schema(description = "Menu options when applicable")
    private List<ChatOption> options;

    @Schema(description = "Whether the bot expects user input")
    private boolean expectsInput;

    @Schema(description = "True only when session is fully ended after rating")
    private boolean completed;

    @Schema(description = "Detected intent code if matched", example = "POLICY_DOCUMENT")
    private String detectedIntent;

    @Schema(description = "Localized acknowledgement when intent is detected")
    private String intentAcknowledgement;

    @Schema(description = "Active response language", example = "en", allowableValues = {"en", "hi", "ta"})
    private String language;

    @Schema(description = "True when redirected to main menu due to unknown request")
    private boolean fallbackToMain;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getFlowCode() {
        return flowCode;
    }

    public void setFlowCode(String flowCode) {
        this.flowCode = flowCode;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<ChatOption> getOptions() {
        return options;
    }

    public void setOptions(List<ChatOption> options) {
        this.options = options;
    }

    public boolean isExpectsInput() {
        return expectsInput;
    }

    public void setExpectsInput(boolean expectsInput) {
        this.expectsInput = expectsInput;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public String getDetectedIntent() {
        return detectedIntent;
    }

    public void setDetectedIntent(String detectedIntent) {
        this.detectedIntent = detectedIntent;
    }

    public String getIntentAcknowledgement() {
        return intentAcknowledgement;
    }

    public void setIntentAcknowledgement(String intentAcknowledgement) {
        this.intentAcknowledgement = intentAcknowledgement;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isFallbackToMain() {
        return fallbackToMain;
    }

    public void setFallbackToMain(boolean fallbackToMain) {
        this.fallbackToMain = fallbackToMain;
    }
}
