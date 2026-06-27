package com.dustailabs.relay.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SchemaValidator {

	private final JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);

	/** Validate {@code data} against a JSON Schema document. */
	public ValidationResult validate(JsonNode data, JsonNode schemaNode) {
		JsonSchema schema = factory.getSchema(schemaNode);
		Set<ValidationMessage> messages = schema.validate(data);
		if (messages.isEmpty()) {
			return ValidationResult.valid();
		}
		List<String> errors = messages.stream().map(ValidationMessage::getMessage).collect(Collectors.toList());
		return ValidationResult.invalid(errors);
	}

	/**
	 * Build the corrective follow-up message sent on a retry — names exactly
	 * what was wrong with the previous attempt rather than just asking
	 * Claude to "try again".
	 */
	public static String buildRetryMessage(List<String> errors) {
		StringBuilder sb = new StringBuilder(
				"Your previous response did not match the required JSON schema. "
						+ "Fix the following issues and reply with corrected JSON only, no other text:\n");
		for (String error : errors) {
			sb.append("- ").append(error).append('\n');
		}
		return sb.toString();
	}
}
