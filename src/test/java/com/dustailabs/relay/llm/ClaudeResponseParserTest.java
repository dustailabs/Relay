package com.dustailabs.relay.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaudeResponseParserTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void stripCodeFenceRemovesJsonFence() {
		String raw = "```json\n{\"a\": 1}\n```";
		assertThat(ClaudeResponseParser.stripCodeFence(raw)).isEqualTo("{\"a\": 1}");
	}

	@Test
	void stripCodeFencePassesThroughUnfencedText() {
		String raw = "{\"a\": 1}";
		assertThat(ClaudeResponseParser.stripCodeFence(raw)).isEqualTo(raw);
	}

	@Test
	void parseJsonParsesValidJson() {
		JsonNode node = ClaudeResponseParser.parseJson("{\"category\": \"billing\"}", mapper);
		assertThat(node.get("category").asText()).isEqualTo("billing");
	}

	@Test
	void parseJsonParsesJsonWrappedInFence() {
		JsonNode node = ClaudeResponseParser.parseJson("```json\n{\"category\": \"billing\"}\n```", mapper);
		assertThat(node.get("category").asText()).isEqualTo("billing");
	}

	@Test
	void parseJsonThrowsClaudeOutputExceptionOnInvalidJson() {
		assertThatThrownBy(() -> ClaudeResponseParser.parseJson("not json at all", mapper))
				.isInstanceOf(ClaudeOutputException.class);
	}
}
