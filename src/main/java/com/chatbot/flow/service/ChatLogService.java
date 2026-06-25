package com.chatbot.flow.service;

import com.chatbot.flow.domain.entity.FlowNode;
import com.chatbot.flow.domain.enums.MessageDirection;
import com.chatbot.flow.domain.enums.NodeType;
import com.chatbot.flow.repository.ChatMessageLogRepository;
import com.chatbot.flow.domain.entity.ChatMessageLog;
import org.springframework.stereotype.Service;

@Service
public class ChatLogService {

    private final ChatMessageLogRepository repository;

    public ChatLogService(ChatMessageLogRepository repository) {
        this.repository = repository;
    }

    public void log(String sessionId, MessageDirection direction, String content, FlowNode node) {
        ChatMessageLog log = new ChatMessageLog();
        log.setSessionId(sessionId);
        log.setDirection(direction);
        log.setContent(mask(content));
        if (node != null) {
            log.setNodeCode(node.getCode());
        }
        repository.save(log);
    }

    private String mask(String content) {
        if (content == null) {
            return null;
        }
        return content.replaceAll("(?<=\\d{2})\\d{6}(?=\\d{2})", "******");
    }
}
