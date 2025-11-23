# Spring AI Chat Agent

A modern chat application built with Spring AI and OpenAI-compatible API, featuring a ChatGPT-like user interface with MCP (Model Context Protocol) tool integration.

## Features

- **Spring AI 1.1.0-M3** integration with local LLM (Qwen3-Next-80B via LM Studio)
- **MCP Tool Integration**: Connect to MCP servers and invoke tools automatically
- ChatGPT-inspired responsive UI with dark/light theme
- **Real-time Streaming Responses**:
  - Token-by-token streaming using Server-Sent Events (SSE)
  - Immediate response display as AI generates text
  - No waiting for complete response
- **Chat History Management with Compression**:
  - Automatic conversation history tracking
  - Sliding window compression strategy
  - Token-based context management (32K context window)
  - Session-based conversation persistence
- REST API for chat interactions
- Beautiful gradient design
- Mobile-responsive layout
- New Chat button to start fresh conversations

## Prerequisites

- Java 21 or higher
- Gradle
- Local LLM server running at `http://127.0.0.1:1234` (e.g., LM Studio)
- MCP server running at `http://127.0.0.1:9091/mcp` (optional, for tool integration)

## Project Structure

```
src/
├── main/
│   ├── java/com/rk/ai/chatagent/
│   │   ├── ChatagentApplication.java
│   │   ├── config/
│   │   │   ├── WebConfig.java
│   │   │   ├── McpProperties.java
│   │   │   └── CustomMcpClientConfiguration.java
│   │   ├── controller/
│   │   │   └── ChatController.java
│   │   ├── dto/
│   │   │   ├── ChatRequest.java
│   │   │   └── ChatResponse.java
│   │   ├── mcp/
│   │   │   ├── McpClientAdapter.java
│   │   │   ├── impl/CustomMcpClientAdapter.java
│   │   │   └── service/McpClientService.java
│   │   └── service/
│   │       ├── ChatService.java
│   │       └── ChatHistoryService.java
│   └── resources/
│       ├── application.properties
│       └── static/
│           ├── index.html
│           ├── styles.css
│           └── app.js
```

## Configuration

The application is configured in `src/main/resources/application.properties`:

```properties
# Server Configuration
server.port=8081

# OpenAI-compatible LLM Configuration (LM Studio)
spring.ai.openai.base-url=http://127.0.0.1:1234
spring.ai.openai.api-key=sk-dummy-key
spring.ai.openai.chat.options.model=qwen/qwen3-next-80b
spring.ai.openai.chat.options.temperature=0.7
spring.ai.openai.chat.options.max-tokens=2000

# MCP Configuration
mcp.client.type=custom
spring.ai.mcp.client.streamable-http.connections.my-mcp-server.url=http://127.0.0.1:9091/mcp
mcp.enable-function-calling=true
```

## Running the Application

1. **Start your local LLM server** (ensure it's running at `http://127.0.0.1:1234`)
   - Example: LM Studio with qwen3-next-80b model

2. **(Optional) Start your MCP server** at `http://127.0.0.1:9091/mcp`

3. **Build and run the application:**

   ```bash
   ./gradlew bootRun
   ```

   Or build and run the JAR:

   ```bash
   ./gradlew build
   java -jar build/libs/chatagent-0.0.1-SNAPSHOT.jar
   ```

4. **Access the UI:**

   Open your browser and navigate to:
   ```
   http://localhost:8081
   ```

## API Endpoints

### Chat Endpoint (Streaming) - **Primary**
- **URL:** `POST /api/chat/stream`
- **Content-Type:** `text/event-stream`
- **Request Body:**
  ```json
  {
    "message": "Hello, how are you?",
    "sessionId": "session_123456"
  }
  ```
  - `sessionId` is optional. If not provided, uses "default" session.
- **Response:** Server-Sent Events stream of text chunks
- **Description:** Streams the AI response token-by-token in real-time

### Chat Endpoint (Non-Streaming)
- **URL:** `POST /api/chat`
- **Request Body:**
  ```json
  {
    "message": "Hello, how are you?",
    "sessionId": "session_123456"
  }
  ```
  - `sessionId` is optional. If not provided, uses "default" session.
- **Response:**
  ```json
  {
    "message": "I'm doing well, thank you! How can I assist you today?",
    "timestamp": "2025-11-18T19:30:00"
  }
  ```
- **Description:** Returns complete response after AI finishes generating (legacy endpoint)

### Clear Chat History
- **URL:** `DELETE /api/chat/history/{sessionId}`
- **Description:** Clears conversation history for a specific session
- **Response:** `History cleared for session: {sessionId}`

### Get Token Count
- **URL:** `GET /api/chat/history/{sessionId}/tokens`
- **Description:** Returns the current token count for a session's history
- **Response:** `15042` (integer)

### Health Check
- **URL:** `GET /api/chat/health`
- **Response:** `Chat service is running!`

## Streaming Response Architecture

The application uses Server-Sent Events (SSE) to stream AI responses in real-time:

### How It Works

1. **Frontend**: Uses Fetch API with ReadableStream to receive chunked responses
2. **Backend**: Spring WebFlux Reactor streams (`Flux<String>`) deliver tokens as they're generated
3. **Spring AI**: ChatClient's `.stream()` method provides reactive streaming from the LLM
4. **Real-time Display**: UI updates incrementally as each token arrives

### Benefits

- **Improved UX**: Users see responses immediately, not after completion
- **Perceived Performance**: Feels faster even if total time is similar
- **Interactive Feel**: More like a real conversation
- **Better for Long Responses**: Users can start reading while AI continues generating

## Chat History Compression Strategy

The application implements an intelligent chat history compression system to manage long conversations efficiently:

### How It Works

1. **Token Tracking**: Each message is analyzed and assigned an estimated token count (~4 chars per token)
2. **Context Window Management**:
   - Maximum context: 32,000 tokens (configured for Qwen3-Next-80B)
   - Reserved tokens for response: 2,000 tokens
   - Effective history limit: 30,000 tokens
3. **Sliding Window Compression**:
   - When history exceeds the limit, keeps the most recent 10 messages
   - Older messages are compressed into a summary message
   - Preserves conversation continuity while staying within limits

### Configuration

You can adjust the compression behavior in `ChatHistoryService.java`:

```java
private static final int MAX_CONTEXT_TOKENS = 32000;  // Model's context window
private static final int RESERVED_TOKENS = 2000;      // Reserved for response
private static final int SLIDING_WINDOW_SIZE = 10;     // Recent messages to keep
```

### Session Management

- Each conversation has a unique `sessionId`
- Frontend auto-generates and persists sessionId in localStorage
- Use the "New Chat" button to start a fresh conversation
- Sessions are stored in-memory (reset on application restart)

## Usage

1. Open the application in your browser
2. Type your message in the input box at the bottom
3. Press Enter or click the send button
4. Wait for the AI response
5. Continue the conversation (history is automatically maintained)
6. Click "New Chat" to start a new conversation

### Keyboard Shortcuts

- **Enter:** Send message
- **Shift + Enter:** New line in message

## Technologies Used

- **Backend:**
  - Spring Boot 3.5.7
  - Spring AI 1.1.0-M3
  - Java 21
  - MCP (Model Context Protocol) Client

- **Frontend:**
  - HTML5
  - CSS3 (with animations and gradients)
  - Vanilla JavaScript
  - Responsive design

## Customization

### Change AI Model
Edit `application.properties`:
```properties
spring.ai.openai.chat.options.model=your-model-name
```

### Adjust Temperature
Edit `application.properties`:
```properties
spring.ai.openai.chat.options.temperature=0.7
```
(Range: 0.0 to 1.0, lower is more deterministic)

### Change UI Colors
Edit `src/main/resources/static/styles.css` and modify the gradient colors:
```css
background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
```

## Troubleshooting

### Application won't start
- Ensure Java 21 is installed: `java -version`
- Check if port 8081 is available (or change it in application.properties)

### Cannot connect to AI
- Verify your local LLM server is running at `http://127.0.0.1:1234`
- Test the endpoint manually: `curl http://127.0.0.1:1234/v1/models`

### UI not loading
- Check browser console for errors
- Ensure static resources are in the correct directory
- Try clearing browser cache

### MCP Tools not working
- Verify MCP server is running at `http://127.0.0.1:9091/mcp`
- Check `mcp.enable-function-calling=true` in application.properties
- Review logs for tool registration messages

## License

This project is for demonstration purposes.
