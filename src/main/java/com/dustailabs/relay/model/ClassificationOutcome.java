package com.dustailabs.relay.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * Result of running {@code EventClassificationService} against one event.
 *
 * @param success    true if validated output was produced within the retry budget
 * @param data       the validated JSON output (null if {@code success} is false)
 * @param errors     validation/parse errors from the final attempt (empty if successful)
 * @param attempts   how many calls to Claude were made
 */
public record ClassificationOutcome(boolean success, JsonNode data, List<String> errors, int attempts) {

	public static ClassificationOutcome success(JsonNode data, int attempts) {
		return new ClassificationOutcome(true, data, List.of(), attempts);
	}

	public static ClassificationOutcome failure(List<String> errors, int attempts) {
		return new ClassificationOutcome(false, null, errors, attempts);
	}
}
