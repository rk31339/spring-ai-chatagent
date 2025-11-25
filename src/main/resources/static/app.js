const API_BASE_URL = 'http://localhost:8081/api/chat';

const messagesContainer = document.getElementById('messagesContainer');
const messageInput = document.getElementById('messageInput');
const sendButton = document.getElementById('sendButton');

let isWaitingForResponse = false;

// Generate or retrieve session ID
let sessionId = localStorage.getItem('chatSessionId');
if (!sessionId) {
    sessionId = 'session_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
    localStorage.setItem('chatSessionId', sessionId);
}

// Auto-resize textarea
messageInput.addEventListener('input', function () {
    this.style.height = 'auto';
    this.style.height = this.scrollHeight + 'px';
});

// Handle Enter key (Shift+Enter for new line)
messageInput.addEventListener('keydown', function (e) {
    if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendMessage();
    }
});

// Send button click
sendButton.addEventListener('click', sendMessage);

// New chat button click
document.getElementById('newChatButton').addEventListener('click', function () {
    if (confirm('Start a new conversation? This will clear the current chat.')) {
        // Generate new session ID
        sessionId = 'session_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
        localStorage.setItem('chatSessionId', sessionId);

        // Clear messages
        messagesContainer.innerHTML = `
            <div class="welcome-message">
                <h2>Welcome to AI Chat Agent</h2>
                <p>Start a conversation by typing your message below</p>
            </div>
        `;

        messageInput.focus();
    }
});

async function sendMessage() {
    const message = messageInput.value.trim();

    if (!message || isWaitingForResponse) {
        return;
    }

    // Remove welcome message if it exists
    const welcomeMessage = document.querySelector('.welcome-message');
    if (welcomeMessage) {
        welcomeMessage.remove();
    }

    // Add user message to UI
    addMessageToUI(message, 'user');

    // Clear input
    messageInput.value = '';
    messageInput.style.height = 'auto';

    // Disable input while waiting
    isWaitingForResponse = true;
    sendButton.disabled = true;
    messageInput.disabled = true;

    // Add typing indicator
    const typingIndicator = addTypingIndicator();

    try {
        // Send message to backend with session ID (streaming endpoint)
        console.log('Sending request to:', API_BASE_URL + '/stream');
        const response = await fetch(API_BASE_URL + '/stream', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                message: message,
                sessionId: sessionId
            })
        });

        console.log('Response status:', response.status);
        console.log('Response headers:', Object.fromEntries(response.headers.entries()));

        if (!response.ok) {
            const errorText = await response.text();
            console.error('Server error:', errorText);
            throw new Error(`Server returned ${response.status}: ${errorText}`);
        }

        // Remove typing indicator
        typingIndicator.remove();

        // Create AI message element for streaming
        const aiMessageDiv = createStreamingMessage();
        const messageContent = aiMessageDiv.querySelector('.message-content');

        // Read the stream
        const reader = response.body.getReader();
        const decoder = new TextDecoder();
        let fullResponse = '';
        let buffer = '';

        // Add streaming cursor
        messageContent.classList.add('streaming-cursor');

        console.log('Starting to read stream...');

        while (true) {
            const { done, value } = await reader.read();

            if (done) {
                console.log('Stream complete, total length:', fullResponse.length);
                // Remove streaming cursor when done
                messageContent.classList.remove('streaming-cursor');
                break;
            }

            // Decode the chunk
            const chunk = decoder.decode(value, { stream: true });
            buffer += chunk;

            // Process SSE format: events are separated by "\n\n"
            const events = buffer.split('\n\n');
            buffer = events.pop(); // Keep incomplete event in buffer

            for (const event of events) {
                if (event.startsWith('data:')) {
                    // Extract content after "data:" prefix
                    // Handle multi-line data fields (data:line1\ndata:line2 or data:line1\nline2)
                    let content = event.substring(5); // Remove first "data:"

                    // If there are additional lines starting with "data:", combine them
                    content = content.split('\ndata:').join('\n');

                    fullResponse += content;
                    console.log('Token (length=' + content.length + '):', JSON.stringify(content));
                }
            }

            // Update the message content in real-time with markdown rendering
            try {
                messageContent.innerHTML = parseMarkdown(fullResponse);
            } catch (e) {
                console.error('Error parsing markdown:', e);
                messageContent.textContent = fullResponse;
            }
            scrollToBottom();
        }

        // Final update with complete response
        console.log('Full response received:');
        console.log('Length:', fullResponse.length);
        console.log('Raw text:', fullResponse);
        console.log('Contains newlines:', fullResponse.includes('\n'));

        if (!fullResponse) {
            console.warn('No response received from server');
            aiMessageDiv.remove();
            addMessageToUI('No response received from the AI. Please try again.', 'ai');
        }

    } catch (error) {
        console.error('Error details:', error);
        typingIndicator.remove();
        addMessageToUI(`Sorry, I encountered an error: ${error.message}. Please check the console for details.`, 'ai');
    } finally {
        // Re-enable input
        isWaitingForResponse = false;
        sendButton.disabled = false;
        messageInput.disabled = false;
        messageInput.focus();
    }
}

function addMessageToUI(message, sender) {
    const messageDiv = document.createElement('div');
    messageDiv.className = `message ${sender}-message`;

    const avatar = sender === 'user' ? 'U' : 'AI';
    const senderName = sender === 'user' ? 'You' : 'AI Assistant';

    let content;
    if (sender === 'ai') {
        try {
            content = parseMarkdown(message);
        } catch (e) {
            console.error('Error parsing markdown in addMessageToUI:', e);
            content = escapeHtml(message);
        }
    } else {
        content = escapeHtml(message);
    }

    messageDiv.innerHTML = `
        <div class="message-header">
            <div class="message-avatar">${avatar}</div>
            <div class="message-sender">${senderName}</div>
        </div>
        <div class="message-content">${content}</div>
    `;

    messagesContainer.appendChild(messageDiv);
    scrollToBottom();
}

function addTypingIndicator() {
    const typingDiv = document.createElement('div');
    typingDiv.className = 'message ai-message';
    typingDiv.id = 'typing-indicator';

    typingDiv.innerHTML = `
        <div class="message-header">
            <div class="message-avatar">AI</div>
            <div class="message-sender">AI Assistant</div>
        </div>
        <div class="typing-indicator">
            <span></span>
            <span></span>
            <span></span>
        </div>
        <div class="tool-execution-hint" style="font-size: 0.85em; color: #666; margin-top: 8px; font-style: italic;">
            🔧 Processing... (may be calling tools)
        </div>
    `;

    messagesContainer.appendChild(typingDiv);
    scrollToBottom();

    return typingDiv;
}

function createStreamingMessage() {
    const messageDiv = document.createElement('div');
    messageDiv.className = 'message ai-message';

    messageDiv.innerHTML = `
        <div class="message-header">
            <div class="message-avatar">AI</div>
            <div class="message-sender">AI Assistant</div>
        </div>
        <div class="message-content"></div>
    `;

    messagesContainer.appendChild(messageDiv);
    scrollToBottom();

    return messageDiv;
}

function scrollToBottom() {
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
}

function escapeHtml(text) {
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

// Simple markdown parser
function parseMarkdown(text) {
    if (!text) return '';

    // Escape HTML first to prevent XSS
    let html = text
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;');

    // Code blocks (must be before inline code)
    html = html.replace(/```(\w+)?\n?([\s\S]*?)```/g, function (match, lang, code) {
        return '<pre><code>' + code.trim() + '</code></pre>';
    });

    // Inline code
    html = html.replace(/`([^`]+)`/g, '<code>$1</code>');

    // Headers (must be at start of line)
    html = html.replace(/^### (.+)$/gim, '<h3>$1</h3>');
    html = html.replace(/^## (.+)$/gim, '<h2>$1</h2>');
    html = html.replace(/^# (.+)$/gim, '<h1>$1</h1>');

    // Bold
    html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');

    // Italic
    html = html.replace(/\*(.+?)\*/g, '<em>$1</em>');

    // Links
    html = html.replace(/\[([^\]]+)\]\(([^\)]+)\)/g, '<a href="$2" target="_blank">$1</a>');

    // Unordered lists
    html = html.replace(/^\* (.+)$/gim, '<li>$1</li>');
    html = html.replace(/(<li>.*<\/li>)/s, '<ul>$1</ul>');

    // Ordered lists
    html = html.replace(/^\d+\. (.+)$/gim, '<li>$1</li>');

    // Paragraphs (double line break)
    html = html.replace(/\n\n+/g, '</p><p>');

    // Single line breaks
    html = html.replace(/\n/g, '<br>');

    // Wrap in paragraph if not already wrapped
    if (!html.startsWith('<h') && !html.startsWith('<pre>') && !html.startsWith('<ul>') && !html.startsWith('<ol>')) {
        html = '<p>' + html + '</p>';
    }

    // Clean up empty paragraphs
    html = html.replace(/<p><\/p>/g, '');
    html = html.replace(/<p>\s*<\/p>/g, '');

    return html;
}

console.log('Custom markdown parser loaded');

// Theme toggle functionality
const themeToggle = document.getElementById('themeToggle');
const currentTheme = localStorage.getItem('theme') || 'light';
document.documentElement.setAttribute('data-theme', currentTheme);

themeToggle.addEventListener('click', () => {
    const theme = document.documentElement.getAttribute('data-theme');
    const newTheme = theme === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', newTheme);
    localStorage.setItem('theme', newTheme);
});

// Focus input on load
window.addEventListener('load', () => {
    messageInput.focus();
});
