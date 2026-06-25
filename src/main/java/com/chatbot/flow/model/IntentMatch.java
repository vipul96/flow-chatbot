package com.chatbot.flow.model;

public class IntentMatch {

    private final String code;
    private final String name;
    private final String targetFlowCode;
    private final String targetNodeCode;
    private final String ackMessage;
    private final String matchedPattern;
    private final int score;

    public IntentMatch(
            String code,
            String name,
            String targetFlowCode,
            String targetNodeCode,
            String ackMessage,
            String matchedPattern,
            int score) {
        this.code = code;
        this.name = name;
        this.targetFlowCode = targetFlowCode;
        this.targetNodeCode = targetNodeCode;
        this.ackMessage = ackMessage;
        this.matchedPattern = matchedPattern;
        this.score = score;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getTargetFlowCode() {
        return targetFlowCode;
    }

    public String getTargetNodeCode() {
        return targetNodeCode;
    }

    public String getAckMessage() {
        return ackMessage;
    }

    public String getMatchedPattern() {
        return matchedPattern;
    }

    public int getScore() {
        return score;
    }
}
