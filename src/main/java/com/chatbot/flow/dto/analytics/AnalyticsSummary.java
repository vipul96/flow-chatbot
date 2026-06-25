package com.chatbot.flow.dto.analytics;

import java.util.List;

public class AnalyticsSummary {

    private AnalyticsOverview overview;
    private List<CountItem> topSearchQueries;
    private List<CountItem> upcomingFeatureRequests;
    private List<CountItem> intentUsage;
    private List<CountItem> flowCompletions;
    private List<CountItem> ratingDistribution;
    private List<CountItem> menuSelections;
    private List<CountItem> languageDistribution;

    public AnalyticsOverview getOverview() {
        return overview;
    }

    public void setOverview(AnalyticsOverview overview) {
        this.overview = overview;
    }

    public List<CountItem> getTopSearchQueries() {
        return topSearchQueries;
    }

    public void setTopSearchQueries(List<CountItem> topSearchQueries) {
        this.topSearchQueries = topSearchQueries;
    }

    public List<CountItem> getUpcomingFeatureRequests() {
        return upcomingFeatureRequests;
    }

    public void setUpcomingFeatureRequests(List<CountItem> upcomingFeatureRequests) {
        this.upcomingFeatureRequests = upcomingFeatureRequests;
    }

    public List<CountItem> getIntentUsage() {
        return intentUsage;
    }

    public void setIntentUsage(List<CountItem> intentUsage) {
        this.intentUsage = intentUsage;
    }

    public List<CountItem> getFlowCompletions() {
        return flowCompletions;
    }

    public void setFlowCompletions(List<CountItem> flowCompletions) {
        this.flowCompletions = flowCompletions;
    }

    public List<CountItem> getRatingDistribution() {
        return ratingDistribution;
    }

    public void setRatingDistribution(List<CountItem> ratingDistribution) {
        this.ratingDistribution = ratingDistribution;
    }

    public List<CountItem> getMenuSelections() {
        return menuSelections;
    }

    public void setMenuSelections(List<CountItem> menuSelections) {
        this.menuSelections = menuSelections;
    }

    public List<CountItem> getLanguageDistribution() {
        return languageDistribution;
    }

    public void setLanguageDistribution(List<CountItem> languageDistribution) {
        this.languageDistribution = languageDistribution;
    }
}
