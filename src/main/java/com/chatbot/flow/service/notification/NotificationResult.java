package com.chatbot.flow.service.notification;

public class NotificationResult {

    private final boolean success;
    private final String message;
    private final String referenceId;

    public NotificationResult(boolean success, String message, String referenceId) {
        this.success = success;
        this.message = message;
        this.referenceId = referenceId;
    }

    public static NotificationResult success(String message, String referenceId) {
        return new NotificationResult(true, message, referenceId);
    }

    public static NotificationResult failure(String message) {
        return new NotificationResult(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getReferenceId() {
        return referenceId;
    }
}
