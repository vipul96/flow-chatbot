package com.chatbot.flow.service;

import com.chatbot.flow.model.ChatSession;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class SessionService {

    private static final String KEY_PREFIX = "chat:session:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration sessionTtl;

    public SessionService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${chatbot.session.ttl-minutes:30}") long ttlMinutes) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.sessionTtl = Duration.ofMinutes(ttlMinutes);
    }

    public ChatSession createSession(String flowCode, Integer flowVersion, String rootNodeCode) {
        ChatSession session = new ChatSession();
        session.setSessionId(UUID.randomUUID().toString());
        session.setFlowCode(flowCode);
        session.setFlowVersion(flowVersion);
        session.setCurrentNodeCode(rootNodeCode);
        save(session);
        return session;
    }

    public Optional<ChatSession> get(String sessionId) {
        String json = redisTemplate.opsForValue().get(KEY_PREFIX + sessionId);
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, ChatSession.class));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to read session: " + sessionId, e);
        }
    }

    public ChatSession require(String sessionId) {
        return get(sessionId).orElseThrow(() -> new IllegalArgumentException("Session not found or expired"));
    }

    public void save(ChatSession session) {
        try {
            String json = objectMapper.writeValueAsString(session);
            redisTemplate.opsForValue().set(KEY_PREFIX + session.getSessionId(), json, sessionTtl);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to save session: " + session.getSessionId(), e);
        }
    }
}
