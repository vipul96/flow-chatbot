package com.chatbot.flow.service;

import com.chatbot.flow.domain.entity.ChatMessageLog;
import com.chatbot.flow.domain.enums.MessageDirection;
import com.chatbot.flow.repository.ChatMessageLogRepository;
import org.springframework.stereotype.Service;

@Service
public class FeedbackService {

    private final ChatMessageLogRepository chatMessageLogRepository;

    public FeedbackService(ChatMessageLogRepository chatMessageLogRepository) {
        this.chatMessageLogRepository = chatMessageLogRepository;
    }

    public void saveRating(String sessionId, String rating) {
        ChatMessageLog log = new ChatMessageLog();
        log.setSessionId(sessionId);
        log.setDirection(MessageDirection.INBOUND);
        log.setContent("SESSION_RATING:" + rating);
        log.setNodeCode("RATING_PROMPT");
        chatMessageLogRepository.save(log);
    }
}
