package com.dustailabs.relay.pipeline;

import com.dustailabs.relay.config.RelayProperties;
import com.dustailabs.relay.llm.ClaudeClient;
import com.dustailabs.relay.llm.ClaudeOutputException;
import com.dustailabs.relay.llm.ClaudeResponseParser;
import com.dustailabs.relay.model.ChatMessage;
import com.dustailabs.relay.model.ClassificationOutcome;
import com.dustailabs.relay.model.IncomingEvent;
import com.dustailabs.relay.validation.SchemaValidator;
import com.dustailabs.relay.validation.ValidationResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs the classification loop for a single event: call Claude, parse its
 * output, validate against the event's schema, and — on failure — retry
 * with a corrective message up to {@code relay.classification.max-retries}
 * times before giving up.
 */
@Service
public class EventClassificationService {

	private static final Logger log = LoggerFactory.getLogger(EventClassificationService.class);

	private final ClaudeClient claudeClient;
	private final SchemaValidator schemaValidator;
	private final ObjectMapper mapper;
	private final RelayProperties properties;

	public EventClassificationService(
			ClaudeClient claudeClient,
			SchemaValidator schemaValidator,
			ObjectMapper mapper,
			RelayProperties properties) {
		this.claudeClient = claudeClient;
		this.schemaValidator = schemaValidator;
		this.mapper = mapper;
		this.properties = properties;
	}

	public ClassificationOutcome classify(IncomingEvent event) {
		JsonNode schema;
		try {
			schema = mapper.readTree(event.schema());
		} catch (Exception ex) {
			return ClassificationOutcome.failure(List.of("Event schema was not valid JSON: " + ex.getMessage()), 0);
		}

		List<ChatMessage> messages = new ArrayList<>();
		messages.add(ChatMessage.user(event.payload()));

		int maxRetries = properties.getClassification().getMaxRetries();
		int maxTokens = properties.getAnthropic().getMaxTokens();
		List<String> lastErrors = List.of();

		for (int attempt = 0; attempt <= maxRetries; attempt++) {
			String rawText;
			try {
				rawText = claudeClient.complete(event.systemPrompt(), messages, maxTokens);
			} catch (Exception ex) {
				log.warn("Claude call failed for event {} on attempt {}: {}", event.id(), attempt, ex.getMessage());
				return ClassificationOutcome.failure(List.of("Claude call failed: " + ex.getMessage()), attempt + 1);
			}

			try {
				JsonNode parsed = ClaudeResponseParser.parseJson(rawText, mapper);
				ValidationResult result = schemaValidator.validate(parsed, schema);
				if (result.valid()) {
					return ClassificationOutcome.success(parsed, attempt + 1);
				}
				lastErrors = result.errors();
			} catch (ClaudeOutputException ex) {
				lastErrors = List.of(ex.getMessage());
			}

			if (attempt < maxRetries) {
				messages.add(ChatMessage.assistant(rawText));
				messages.add(ChatMessage.user(SchemaValidator.buildRetryMessage(lastErrors)));
			}
		}

		log.warn("Event {} failed validation after {} attempts: {}", event.id(), maxRetries + 1, lastErrors);
		return ClassificationOutcome.failure(lastErrors, maxRetries + 1);
	}
}
