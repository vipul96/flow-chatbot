package com.chatbot.flow.repository;

import com.chatbot.flow.domain.entity.AnalyticsEvent;
import com.chatbot.flow.domain.enums.AnalyticsEventType;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnalyticsEventRepository extends JpaRepository<AnalyticsEvent, Long> {

    long countByEventTypeAndCreatedAtAfter(AnalyticsEventType eventType, Instant since);

    @Query(value = """
            SELECT event_value AS label, COUNT(*) AS count
            FROM analytics_event
            WHERE event_type = :eventType
              AND created_at >= :since
              AND event_value IS NOT NULL
            GROUP BY event_value
            ORDER BY count DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> countGroupedByEventValue(
            @Param("eventType") String eventType,
            @Param("since") Instant since,
            @Param("limit") int limit);

    @Query(value = """
            SELECT event_key AS label, COUNT(*) AS count
            FROM analytics_event
            WHERE event_type = :eventType
              AND created_at >= :since
              AND event_key IS NOT NULL
            GROUP BY event_key
            ORDER BY count DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> countGroupedByEventKey(
            @Param("eventType") String eventType,
            @Param("since") Instant since,
            @Param("limit") int limit);

    @Query(value = """
            SELECT language AS label, COUNT(*) AS count
            FROM analytics_event
            WHERE created_at >= :since
              AND language IS NOT NULL
            GROUP BY language
            ORDER BY count DESC
            """, nativeQuery = true)
    List<Object[]> countGroupedByLanguage(@Param("since") Instant since);

    @Query(value = """
            SELECT AVG(CAST(event_value AS DECIMAL(3,1)))
            FROM analytics_event
            WHERE event_type = 'RATING'
              AND created_at >= :since
            """, nativeQuery = true)
    Double averageRatingSince(@Param("since") Instant since);
}
