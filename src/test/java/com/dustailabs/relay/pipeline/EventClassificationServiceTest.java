package com.dustailabs.relay.pipeline;

import com.dustailabs.relay.config.RelayProperties;
import com.dustailabs.relay.llm.ClaudeClient;
import com.dustailabs.relay.model.ChatMessage;
import com.dustailabs.relay.model.ClassificationOutcome;
import com.dustailabs.relay.model.IncomingEvent;
import com.dustailabs.relay.validation.SchemaValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventClassificationServiceTest {

	private static final String SCHEMA = """
			{
			  "type": "object",
			  "required": ["category"],
			  "properties": { "category": { "type": "string", "enum": ["billing", "technical"] } }
			}
			""";

	private ClaudeClient claudeClient;
	private EventClassificationService service;

	@BeforeEach
	void setUp() {
		claudeClient = mock(ClaudeClient.class);
		ObjectMapper mapper = new ObjectMapper();
		SchemaValidator schemaValidator = new SchemaValidator();

		RelayProperties properties = new RelayProperties();
		properties.getClassification().setMaxRetries(2);
		properties.getAnthropic().setMaxTokens(256);

		service = new EventClassificationService(claudeClient, schemaValidator, mapper, properties);
	}

	private IncomingEvent event(String payload) {
		return new IncomingEvent("evt-1", "support_ticket", payload, SCHEMA, "classify this ticket");
	}

	@Test
	void firstTryValidResponseSucceedsWithoutRetrying() {
		when(claudeClient.complete(any(), any(), anyInt())).thenReturn("{\"category\": \"billing\"}");

		ClassificationOutcome outcome = service.classify(event("I was charged twice"));

		assertThat(outcome.success()).isTrue();
		assertThat(outcome.attempts()).isEqualTo(1);
		assertThat(outcome.data().get("category").asText()).isEqualTo("billing");
		verify(claudeClient, times(1)).complete(any(), any(), anyInt());
	}

	@Test
	void retriesOnceOnInvalidOutputThenSucceeds() {
		when(claudeClient.complete(any(), any(), anyInt()))
				.thenReturn("{\"category\": \"not-a-real-category\"}")
				.thenReturn("{\"category\": \"technical\"}");

		ClassificationOutcome outcome = service.classify(event("app crashed"));

		assertThat(outcome.success()).isTrue();
		assertThat(outcome.attempts()).isEqualTo(2);
		verify(claudeClient, times(2)).complete(any(), any(), anyInt());
	}

	@Test
	void exhaustsRetriesAndReturnsFailure() {
		when(claudeClient.complete(any(), any(), anyInt())).thenReturn("{\"category\": \"still-wrong\"}");

		ClassificationOutcome outcome = service.classify(event("unclear ticket"));

		assertThat(outcome.success()).isFalse();
		assertThat(outcome.attempts()).isEqualTo(3); // initial + 2 retries
		assertThat(outcome.errors()).isNotEmpty();
		verify(claudeClient, times(3)).complete(any(), any(), anyInt());
	}

	@Test
	void retryMessageIsAppendedToConversationHistory() {
		when(claudeClient.complete(any(), any(), anyInt()))
				.thenReturn("{\"category\": \"nope\"}")
				.thenReturn("{\"category\": \"billing\"}");

		service.classify(event("billing issue"));

		var captor = org.mockito.ArgumentCaptor.forClass(List.class);
		verify(claudeClient, times(2)).complete(any(), captor.capture(), anyInt());

		@SuppressWarnings("unchecked")
		List<ChatMessage> secondCallMessages = (List<ChatMessage>) captor.getAllValues().get(1);
		boolean hasCorrectiveMessage = secondCallMessages.stream()
				.anyMatch(m -> m.content().contains("did not match"));
		assertThat(hasCorrectiveMessage).isTrue();
	}

	@Test
	void invalidSchemaJsonFailsImmediatelyWithoutCallingClaude() {
		IncomingEvent badEvent = new IncomingEvent("evt-2", "support_ticket", "x", "not valid json schema", "classify");

		ClassificationOutcome outcome = service.classify(badEvent);

		assertThat(outcome.success()).isFalse();
		assertThat(outcome.attempts()).isEqualTo(0);
		verify(claudeClient, times(0)).complete(any(), any(), anyInt());
	}
}
