package com.chatbot.flow.controller;

import com.chatbot.flow.dto.analytics.AnalyticsSummary;
import com.chatbot.flow.dto.analytics.CountItem;
import com.chatbot.flow.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics", description = "Chatbot usage analytics and insights")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Operation(summary = "Full analytics dashboard data")
    @GetMapping("/summary")
    public AnalyticsSummary summary(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "10") int limit) {
        return analyticsService.getSummary(days, limit);
    }

    @Operation(summary = "Most common user search queries / messages")
    @GetMapping("/top-queries")
    public List<CountItem> topQueries(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "10") int limit) {
        return analyticsService.getTopSearchQueries(days, limit);
    }

    @Operation(summary = "Unknown requests — potential upcoming features / new intents")
    @GetMapping("/upcoming-features")
    public List<CountItem> upcomingFeatures(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "10") int limit) {
        return analyticsService.getUpcomingFeatureRequests(days, limit);
    }
}
