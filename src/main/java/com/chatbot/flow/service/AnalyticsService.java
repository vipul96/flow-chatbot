package com.chatbot.flow.service;

import com.chatbot.flow.domain.entity.AnalyticsEvent;
import com.chatbot.flow.domain.enums.AnalyticsEventType;
import com.chatbot.flow.dto.analytics.AnalyticsOverview;
import com.chatbot.flow.dto.analytics.AnalyticsSummary;
import com.chatbot.flow.dto.analytics.CountItem;
import com.chatbot.flow.repository.AnalyticsEventRepository;
import com.chatbot.flow.repository.ChatMessageLogRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private final AnalyticsEventRepository analyticsEventRepository;
    private final ChatMessageLogRepository chatMessageLogRepository;

    public AnalyticsService(
            AnalyticsEventRepository analyticsEventRepository,
            ChatMessageLogRepository chatMessageLogRepository) {
        this.analyticsEventRepository = analyticsEventRepository;
        this.chatMessageLogRepository = chatMessageLogRepository;
    }

    public void record(
            String sessionId,
            AnalyticsEventType eventType,
            String eventKey,
            String eventValue,
            String flowCode,
            String language) {
        AnalyticsEvent event = new AnalyticsEvent();
        event.setSessionId(sessionId);
        event.setEventType(eventType);
        event.setEventKey(eventKey);
        event.setEventValue(eventValue);
        event.setFlowCode(flowCode);
        event.setLanguage(language);
        analyticsEventRepository.save(event);
    }

    public AnalyticsSummary getSummary(int days, int limit) {
        Instant since = Instant.now().minus(days, ChronoUnit.DAYS);

        AnalyticsSummary summary = new AnalyticsSummary();
        summary.setOverview(buildOverview(since));
        summary.setTopSearchQueries(mapRows(chatMessageLogRepository.topInboundQueries(since, limit)));
        summary.setUpcomingFeatureRequests(mapRows(analyticsEventRepository.countGroupedByEventValue(
                AnalyticsEventType.UNKNOWN_INTENT.name(), since, limit)));
        summary.setIntentUsage(mapRows(analyticsEventRepository.countGroupedByEventKey(
                AnalyticsEventType.INTENT_MATCHED.name(), since, limit)));
        summary.setFlowCompletions(mapRows(analyticsEventRepository.countGroupedByEventKey(
                AnalyticsEventType.FLOW_COMPLETED.name(), since, limit)));
        summary.setMenuSelections(mapRows(analyticsEventRepository.countGroupedByEventKey(
                AnalyticsEventType.MENU_SELECTION.name(), since, limit)));
        summary.setRatingDistribution(mapRows(analyticsEventRepository.countGroupedByEventValue(
                AnalyticsEventType.RATING.name(), since, limit)));
        summary.setLanguageDistribution(mapRows(analyticsEventRepository.countGroupedByLanguage(since)));
        return summary;
    }

    public List<CountItem> getTopSearchQueries(int days, int limit) {
        Instant since = Instant.now().minus(days, ChronoUnit.DAYS);
        return mapRows(chatMessageLogRepository.topInboundQueries(since, limit));
    }

    public List<CountItem> getUpcomingFeatureRequests(int days, int limit) {
        Instant since = Instant.now().minus(days, ChronoUnit.DAYS);
        return mapRows(analyticsEventRepository.countGroupedByEventValue(
                AnalyticsEventType.UNKNOWN_INTENT.name(), since, limit));
    }

    private AnalyticsOverview buildOverview(Instant since) {
        AnalyticsOverview overview = new AnalyticsOverview();
        overview.setTotalSessions(chatMessageLogRepository.countDistinctSessionsSince(since));
        overview.setTotalMessages(chatMessageLogRepository.countByCreatedAtAfter(since));
        overview.setTotalIntentsMatched(analyticsEventRepository.countByEventTypeAndCreatedAtAfter(
                AnalyticsEventType.INTENT_MATCHED, since));
        overview.setTotalUnknownIntents(analyticsEventRepository.countByEventTypeAndCreatedAtAfter(
                AnalyticsEventType.UNKNOWN_INTENT, since));
        overview.setTotalFlowCompletions(analyticsEventRepository.countByEventTypeAndCreatedAtAfter(
                AnalyticsEventType.FLOW_COMPLETED, since));
        overview.setTotalRatings(analyticsEventRepository.countByEventTypeAndCreatedAtAfter(
                AnalyticsEventType.RATING, since));
        Double avg = analyticsEventRepository.averageRatingSince(since);
        overview.setAverageRating(avg == null ? 0.0 : Math.round(avg * 10.0) / 10.0);
        return overview;
    }

    private List<CountItem> mapRows(List<Object[]> rows) {
        return rows.stream()
                .map(row -> new CountItem(String.valueOf(row[0]), ((Number) row[1]).longValue()))
                .toList();
    }
}
