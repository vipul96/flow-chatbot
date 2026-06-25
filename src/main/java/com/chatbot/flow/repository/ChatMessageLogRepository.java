package com.chatbot.flow.repository;

import com.chatbot.flow.domain.entity.ChatMessageLog;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatMessageLogRepository extends JpaRepository<ChatMessageLog, Long> {

    long countByCreatedAtAfter(Instant since);

    @Query("SELECT COUNT(DISTINCT c.sessionId) FROM ChatMessageLog c WHERE c.createdAt >= :since")
    long countDistinctSessionsSince(@Param("since") Instant since);

    @Query(value = """
            SELECT LOWER(TRIM(content)) AS label, COUNT(*) AS count
            FROM chat_message_log
            WHERE direction = 'INBOUND'
              AND created_at >= :since
              AND content IS NOT NULL
              AND LENGTH(TRIM(content)) > 2
              AND content NOT REGEXP '^[0-9]+$'
              AND LOWER(TRIM(content)) NOT IN ('hi', 'hello', 'hey', 'namaste', 'vanakkam', 'yes', 'no', 'y', 'n')
            GROUP BY LOWER(TRIM(content))
            ORDER BY count DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> topInboundQueries(@Param("since") Instant since, @Param("limit") int limit);
}
