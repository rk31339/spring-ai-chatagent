# MCP Client Feature Flag Implementation

## Overview

This document describes the feature flag implementation that allows switching between different MCP (Model Context Protocol) client implementations via configuration.

## Why Was This Needed?

You asked about using Spring AI's official `spring-ai-starter-mcp-client` artifact. The challenge is:

- **Spring AI 2.0.0-SNAPSHOT** has the official MCP starter but has critical compatibility issues (RetryListener, RestClientAutoConfiguration missing)
- **Spring AI 1.0.0-M4** (stable) doesn't have the MCP starter yet but works reliably

The feature flag allows you to:
1. Use the custom MCP client now (production-ready)
2. Easily migrate to the official client when Spring AI 2.0.0 becomes stable
3. Switch between implementations without code changes

## Architecture

### Components Created

1. **McpClientAdapter.java** - Interface
   - Location: `src/main/java/com/rk/ai/chatagent/mcp/McpClientAdapter.java`
   - Abstraction layer for MCP client implementations
   - Methods: `getFunctionRegistry()`, `getToolMetadata()`, `listTools()`, `callTool()`

2. **CustomMcpClientAdapter.java** - Implementation
   - Location: `src/main/java/com/rk/ai/chatagent/mcp/impl/CustomMcpClientAdapter.java`
   - Wraps existing McpClientService and McpFunctionAdapter
   - Production-ready, actively used

3. **OfficialMcpClientAdapter.java** - Placeholder Implementation
   - Location: `src/main/java/com/rk/ai/chatagent/mcp/impl/OfficialMcpClientAdapter.java`
   - Placeholder for Spring AI's official MCP client
   - Contains TODO comments for future implementation

4. **CustomMcpClientConfiguration.java** - Conditional Configuration
   - Location: `src/main/java/com/rk/ai/chatagent/config/CustomMcpClientConfiguration.java`
   - Active when `mcp.client.type=custom` (default)
   - Uses `@ConditionalOnProperty` annotation

5. **OfficialMcpClientConfiguration.java** - Conditional Configuration
   - Location: `src/main/java/com/rk/ai/chatagent/config/OfficialMcpClientConfiguration.java`
   - Active when `mcp.client.type=official`
   - Ready for Spring AI 2.0.0+ integration

6. **McpProperties.java** - Configuration Properties
   - Location: `src/main/java/com/rk/ai/chatagent/config/McpProperties.java`
   - Type-safe configuration properties
   - Enum for client types: CUSTOM, OFFICIAL, LEGACY

## Configuration

### application.properties

```properties
# MCP Client Type Configuration
# Options: custom, official, legacy
# Default: custom
mcp.client.type=custom

# MCP Server URL
mcp.server.url=http://127.0.0.1:9091/mcp
```

### How It Works

The feature flag uses Spring Boot's `@ConditionalOnProperty` annotation:

1. At application startup, Spring Boot checks `mcp.client.type` property
2. Only the matching configuration class is activated
3. The corresponding MCP client adapter is instantiated
4. ChatService autowires the `McpClientAdapter` interface (gets the active implementation)

## Switching Between Implementations

### Currently Using: Custom Client (Default)

**Status:** Production-ready ✅

**Configuration:**
```properties
mcp.client.type=custom
```

**Dependencies (build.gradle):**
```gradle
ext {
    set('springAiVersion', "1.0.0-M4")
}

dependencies {
    implementation 'org.springframework.ai:spring-ai-openai-spring-boot-starter'
    // No MCP starter needed - using custom implementation
}
```

### Future: Official Spring AI Client

**Status:** Waiting for Spring AI 2.0.0 stable ⏳

**When to migrate:**
- Spring AI 2.0.0 (or later) is released as stable
- No more RetryListener or autoconfiguration issues

**Migration steps:**

1. Update build.gradle:
```gradle
ext {
    set('springAiVersion', "2.0.0")  // Or later stable version
}

dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-mcp-client'
    implementation 'org.springframework.ai:spring-ai-openai-spring-boot-starter'
}
```

2. Implement OfficialMcpClientAdapter.java (remove TODOs and integrate with Spring AI's MCP client)

3. Update application.properties:
```properties
mcp.client.type=official
```

4. Test and verify

### Rollback

If the official client has issues, simply change the property:
```properties
mcp.client.type=custom
```

No code changes or rebuild required!

## Testing

### Build and Test
```bash
./gradlew clean build
./gradlew bootRun
```

### Verify Feature Flag
Check the logs for:
```
INFO  Initializing CUSTOM MCP client adapter
INFO  Initializing custom MCP client adapter...
```

Or with `mcp.client.type=official`:
```
INFO  Initializing OFFICIAL Spring AI MCP client adapter
```

### Test with MCP Server
1. Start your MCP server:
```bash
npx -y mcp-remote http://127.0.0.1:9091/mcp
```

2. Start the application:
```bash
./gradlew bootRun
```

3. Check logs for tool registration:
```
INFO  Registered MCP tool: <tool-name> - <description>
INFO  Successfully registered X MCP tools
```

## Files Modified

### New Files
- `src/main/java/com/rk/ai/chatagent/mcp/McpClientAdapter.java`
- `src/main/java/com/rk/ai/chatagent/mcp/impl/CustomMcpClientAdapter.java`
- `src/main/java/com/rk/ai/chatagent/mcp/impl/OfficialMcpClientAdapter.java`
- `src/main/java/com/rk/ai/chatagent/config/CustomMcpClientConfiguration.java`
- `src/main/java/com/rk/ai/chatagent/config/OfficialMcpClientConfiguration.java`
- `src/main/java/com/rk/ai/chatagent/config/McpProperties.java`

### Modified Files
- `src/main/java/com/rk/ai/chatagent/config/McpConfiguration.java` - Disabled by default (legacy)
- `src/main/resources/application.properties` - Added `mcp.client.type` configuration
- `build.gradle` - Ensured Spring AI 1.0.0-M4 is used (stable)
- `MCP_INTEGRATION_GUIDE.md` - Added architecture diagram and migration guide

## Benefits

1. **No Vendor Lock-in**: Easy to switch between custom and official implementations
2. **Future-Proof**: Ready to migrate to Spring AI's official MCP client when stable
3. **Zero Downtime**: Switch implementations with just a configuration change
4. **Type-Safe**: Configuration properties with enums prevent typos
5. **Production-Ready**: Custom implementation works reliably today
6. **Migration Path**: Clear path to official implementation when available

## Current Status

✅ Feature flag implementation complete
✅ Custom MCP client working (default)
✅ Official MCP client placeholder ready
✅ Application builds successfully
✅ Application runs successfully
✅ Documentation updated

## Next Steps

1. **Monitor Spring AI Releases**: Watch for Spring AI 2.0.0 stable release
2. **Test Official Client**: Once Spring AI 2.0.0 is stable, implement OfficialMcpClientAdapter
3. **Gradual Migration**: Test official client in development before switching production

## Questions?

Refer to `MCP_INTEGRATION_GUIDE.md` for detailed integration documentation.
