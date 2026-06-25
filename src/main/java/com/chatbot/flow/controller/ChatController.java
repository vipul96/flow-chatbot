package com.chatbot.flow.controller;

import com.chatbot.flow.dto.ChatRequest;
import com.chatbot.flow.dto.ChatResponse;
import com.chatbot.flow.engine.FlowEngine;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat", description = "Conversational flow chatbot APIs")
public class ChatController {

    private final FlowEngine flowEngine;

    public ChatController(FlowEngine flowEngine) {
        this.flowEngine = flowEngine;
    }

    @Operation(
            summary = "Send a chat message",
            description = "Start or continue a conversation. Omit sessionId on the first message. "
                    + "Supports intent detection, multilingual responses (en/hi/ta), and session state in Redis.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bot response",
                    content = @Content(schema = @Schema(implementation = ChatResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid session or bad request"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/message")
    public ResponseEntity<ChatResponse> message(@RequestBody ChatRequest request) {
        ChatResponse response = flowEngine.handleMessage(
                request.getSessionId(), request.getMessage(), request.getLanguage());
        return ResponseEntity.ok(response);
    }
}
