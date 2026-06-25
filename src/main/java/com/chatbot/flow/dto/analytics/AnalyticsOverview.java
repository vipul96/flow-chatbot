package com.chatbot.flow.dto.analytics;

public class AnalyticsOverview {

    private long totalSessions;
    private long totalMessages;
    private long totalIntentsMatched;
    private long totalUnknownIntents;
    private long totalFlowCompletions;
    private long totalRatings;
    private double averageRating;

    public long getTotalSessions() {
        return totalSessions;
    }

    public void setTotalSessions(long totalSessions) {
        this.totalSessions = totalSessions;
    }

    public long getTotalMessages() {
        return totalMessages;
    }

    public void setTotalMessages(long totalMessages) {
        this.totalMessages = totalMessages;
    }

    public long getTotalIntentsMatched() {
        return totalIntentsMatched;
    }

    public void setTotalIntentsMatched(long totalIntentsMatched) {
        this.totalIntentsMatched = totalIntentsMatched;
    }

    public long getTotalUnknownIntents() {
        return totalUnknownIntents;
    }

    public void setTotalUnknownIntents(long totalUnknownIntents) {
        this.totalUnknownIntents = totalUnknownIntents;
    }

    public long getTotalFlowCompletions() {
        return totalFlowCompletions;
    }

    public void setTotalFlowCompletions(long totalFlowCompletions) {
        this.totalFlowCompletions = totalFlowCompletions;
    }

    public long getTotalRatings() {
        return totalRatings;
    }

    public void setTotalRatings(long totalRatings) {
        this.totalRatings = totalRatings;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }
}
