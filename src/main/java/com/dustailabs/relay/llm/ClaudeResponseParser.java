package com.dustailabs.relay.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pulls a JSON value out of Claude's raw text response.
 *
 * Kept free of any Spring or network dependency — same principle as
 * Cairn's {@code crew/parsing.py} and Sluice's {@code validation.ts}:
 * the part of the pipeline that decides whether output is trustworthy
 * should be testable in complete isolation from the framework around it.
 */
public final class ClaudeResponseParser {

	private static final Pattern CODE_FENCE = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)\\s*```");

	private ClaudeResponseParser() {
	}

	/** Strip a ```json ... ``` fence if present, otherwise return the input trimmed. */
	public static String stripCodeFence(String raw) {
		Matcher matcher = CODE_FENCE.matcher(raw);
		return matcher.find() ? matcher.group(1).trim() : raw.trim();
	}

	/**
	 * Parse Claude's raw text into a {@link JsonNode}.
	 *
	 * @throws ClaudeOutputException if the cleaned text is not valid JSON
	 */
	public static JsonNode parseJson(String raw, ObjectMapper mapper) {
		String cleaned = stripCodeFence(raw);
		try {
			return mapper.readTree(cleaned);
		} catch (Exception ex) {
			throw new ClaudeOutputException("Claude's output was not valid JSON: " + ex.getMessage(), ex);
		}
	}
}
