package com.rk.ai.chatagent.service;

import com.rk.ai.chatagent.model.ChatMessage;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatHistoryService {

    // Store conversation history per session
    private final Map<String, List<ChatMessage>> sessionHistories = new ConcurrentHashMap<>();

    // Configuration based on model context window
    private static final int MAX_CONTEXT_TOKENS = 32000; // Qwen3-Next-80B has large context
    private static final int RESERVED_TOKENS = 2000; // Reserve for response
    private static final int SLIDING_WINDOW_SIZE = 10; // Keep last N messages at minimum

    public void addMessage(String sessionId, ChatMessage message) {
        sessionHistories.computeIfAbsent(sessionId, k -> new ArrayList<>()).add(message);
    }

    public List<ChatMessage> getHistory(String sessionId) {
        return sessionHistories.getOrDefault(sessionId, new ArrayList<>());
    }

    public List<ChatMessage> getCompressedHistory(String sessionId) {
        List<ChatMessage> fullHistory = getHistory(sessionId);

        if (fullHistory.isEmpty()) {
            return new ArrayList<>();
        }

        // Calculate total tokens in history
        int totalTokens = fullHistory.stream()
                .mapToInt(ChatMessage::getEstimatedTokens)
                .sum();

        // If within limit, return full history
        if (totalTokens <= (MAX_CONTEXT_TOKENS - RESERVED_TOKENS)) {
            return new ArrayList<>(fullHistory);
        }

        // Apply compression strategy: Sliding window
        return applySlidingWindowCompression(fullHistory);
    }

    private List<ChatMessage> applySlidingWindowCompression(List<ChatMessage> history) {
        List<ChatMessage> compressed = new ArrayList<>();

        // Always keep the first message (system prompt if any) and recent messages
        int startIndex = Math.max(0, history.size() - SLIDING_WINDOW_SIZE);

        // Add a summary message if we're compressing
        if (startIndex > 0) {
            ChatMessage summaryMessage = new ChatMessage(
                "system",
                String.format("[Previous conversation history compressed. %d earlier messages omitted for context management.]", startIndex)
            );
            compressed.add(summaryMessage);
        }

        // Add recent messages
        for (int i = startIndex; i < history.size(); i++) {
            compressed.add(history.get(i));
        }

        return compressed;
    }

    public void clearHistory(String sessionId) {
        sessionHistories.remove(sessionId);
    }

    public int getHistoryTokenCount(String sessionId) {
        return getHistory(sessionId).stream()
                .mapToInt(ChatMessage::getEstimatedTokens)
                .sum();
    }
}