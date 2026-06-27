package com.dustailabs.relay.llm;

import com.dustailabs.relay.model.ChatMessage;

import java.util.List;

public interface ClaudeClient {

	/**
	 * Send a system prompt + message history to Claude and return the raw
	 * text of its reply (not yet parsed or validated).
	 */
	String complete(String systemPrompt, List<ChatMessage> messages, int maxTokens);
}
