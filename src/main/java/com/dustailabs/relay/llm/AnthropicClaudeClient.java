package com.dustailabs.relay.llm;

import com.dustailabs.relay.config.RelayProperties;
import com.dustailabs.relay.model.ChatMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Calls Anthropic's {@code /v1/messages} endpoint via the credential-bearing
 * {@link RestClient} configured in {@code AppConfig}.
 *
 * This is the only class in the codebase that makes a real network call —
 * everything that uses {@link ClaudeClient} (the interface, not this class)
 * is tested against a mock, the same boundary Cairn and Sluice draw around
 * their respective LLM calls.
 */
@Component
public class AnthropicClaudeClient implements ClaudeClient {

	private final RestClient restClient;
	private final RelayProperties properties;
	private final ObjectMapper mapper;

	public AnthropicClaudeClient(RestClient anthropicRestClient, RelayProperties properties, ObjectMapper mapper) {
		this.restClient = anthropicRestClient;
		this.properties = properties;
		this.mapper = mapper;
	}

	@Override
	public String complete(String systemPrompt, List<ChatMessage> messages, int maxTokens) {
		ObjectNode body = mapper.createObjectNode();
		body.put("model", properties.getAnthropic().getModel());
		body.put("max_tokens", maxTokens);
		body.put("system", systemPrompt);

		ArrayNode messagesNode = body.putArray("messages");
		for (ChatMessage message : messages) {
			ObjectNode messageNode = messagesNode.addObject();
			messageNode.put("role", message.role());
			messageNode.put("content", message.content());
		}

		JsonNode response = restClient.post()
				.uri("/v1/messages")
				.body(body)
				.retrieve()
				.body(JsonNode.class);

		if (response == null) {
			throw new ClaudeOutputException("Anthropic API returned an empty response body.");
		}

		JsonNode content = response.path("content");
		for (JsonNode block : content) {
			if ("text".equals(block.path("type").asText())) {
				return block.path("text").asText();
			}
		}
		throw new ClaudeOutputException("Claude response contained no text content block.");
	}
}
