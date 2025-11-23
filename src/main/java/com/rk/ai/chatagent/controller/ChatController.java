package com.rk.ai.chatagent.controller;

import com.rk.ai.chatagent.dto.ChatRequest;
import com.rk.ai.chatagent.dto.ChatResponse;
import com.rk.ai.chatagent.service.ChatService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        try {
            // Use provided sessionId or generate default
            String sessionId = request.getSessionId() != null ? request.getSessionId() : "default";
            String response = chatService.chat(sessionId, request.getMessage());
            return ResponseEntity.ok(new ChatResponse(response));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ChatResponse("Error: " + e.getMessage()));
        }
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@RequestBody ChatRequest request) {
        // Use provided sessionId or generate default
        String sessionId = request.getSessionId() != null ? request.getSessionId() : "default";
        return chatService.chatStream(sessionId, request.getMessage());
    }

    @DeleteMapping("/history/{sessionId}")
    public ResponseEntity<String> clearHistory(@PathVariable String sessionId) {
        chatService.clearHistory(sessionId);
        return ResponseEntity.ok("History cleared for session: " + sessionId);
    }

    @GetMapping("/history/{sessionId}/tokens")
    public ResponseEntity<Integer> getHistoryTokens(@PathVariable String sessionId) {
        int tokens = chatService.getHistoryTokenCount(sessionId);
        return ResponseEntity.ok(tokens);
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Chat service is running!");
    }
}
