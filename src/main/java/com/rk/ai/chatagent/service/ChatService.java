package com.rk.ai.chatagent.service;

import com.rk.ai.chatagent.config.McpProperties;
import com.rk.ai.chatagent.model.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);

    private final ChatClient chatClient;
    private final ChatHistoryService historyService;
    private final boolean enableFunctionCalling;

    public ChatService(
            ChatClient.Builder chatClientBuilder,
            ChatHistoryService historyService,
            org.springframework.ai.tool.ToolCallbackProvider toolCallbackProvider,
            McpProperties mcpProperties) {
        this.historyService = historyService;
        this.enableFunctionCalling = mcpProperties.isEnableFunctionCalling();

        // Build ChatClient with MCP tools from ToolCallbackProvider
        ChatClient.Builder builder = chatClientBuilder
                .defaultSystem(
                        "You are a helpful assistant. You have access to tools that can help you answer questions. " +
                                "When you need information or to perform actions, use the available tools automatically.");

        // In Spring AI 1.1.0-M3, we use ToolCallbackProvider which is auto-configured
        // by the MCP starter
        if (enableFunctionCalling && toolCallbackProvider != null) {
            logger.info("Registering MCP tools from ToolCallbackProvider");
            builder = builder.defaultToolCallbacks(toolCallbackProvider);
        } else {
            logger.info("Function calling is disabled. MCP tools will NOT be registered for automatic execution.");
        }

        this.chatClient = builder.build();

        logger.info("ChatService initialized with MCP tools available for automatic execution");
    }

    public String chat(String sessionId, String userMessage) {
        // Add user message to history
        ChatMessage userChatMessage = new ChatMessage("user", userMessage);
        historyService.addMessage(sessionId, userChatMessage);

        // Get compressed history
        List<ChatMessage> compressedHistory = historyService.getCompressedHistory(sessionId);

        // Convert to Spring AI Message format
        List<Message> messages = new ArrayList<>();
        for (ChatMessage msg : compressedHistory) {
            if ("user".equals(msg.getRole())) {
                messages.add(new UserMessage(msg.getContent()));
            } else if ("assistant".equals(msg.getRole())) {
                messages.add(new AssistantMessage(msg.getContent()));
            } else if ("system".equals(msg.getRole())) {
                messages.add(new org.springframework.ai.chat.messages.SystemMessage(msg.getContent()));
            }
        }

        // Build prompt
        ChatClient.ChatClientRequestSpec prompt = chatClient.prompt().messages(messages);

        // Get AI response (tools are already registered in the builder)
        String response = prompt.call().content();

        // Add assistant response to history
        ChatMessage assistantMessage = new ChatMessage("assistant", response);
        historyService.addMessage(sessionId, assistantMessage);

        return response;
    }

    public Flux<String> chatStream(String sessionId, String userMessage) {
        // Add user message to history
        ChatMessage userChatMessage = new ChatMessage("user", userMessage);
        historyService.addMessage(sessionId, userChatMessage);

        // Get compressed history
        List<ChatMessage> compressedHistory = historyService.getCompressedHistory(sessionId);

        // Convert to Spring AI Message format
        List<Message> messages = new ArrayList<>();
        for (ChatMessage msg : compressedHistory) {
            if ("user".equals(msg.getRole())) {
                messages.add(new UserMessage(msg.getContent()));
            } else if ("assistant".equals(msg.getRole())) {
                messages.add(new AssistantMessage(msg.getContent()));
            } else if ("system".equals(msg.getRole())) {
                messages.add(new org.springframework.ai.chat.messages.SystemMessage(msg.getContent()));
            }
        }

        // Build prompt
        ChatClient.ChatClientRequestSpec prompt = chatClient.prompt().messages(messages);

        // Stream AI response (tools are already registered in the builder)
        Flux<String> responseStream = prompt.stream().content();

        // Collect the full response and add to history
        StringBuilder fullResponse = new StringBuilder();
        return responseStream.doOnNext(fullResponse::append)
                .doOnComplete(() -> {
                    ChatMessage assistantMessage = new ChatMessage("assistant", fullResponse.toString());
                    historyService.addMessage(sessionId, assistantMessage);
                });
    }

    public void clearHistory(String sessionId) {
        historyService.clearHistory(sessionId);
    }

    public int getHistoryTokenCount(String sessionId) {
        return historyService.getHistoryTokenCount(sessionId);
    }
}
