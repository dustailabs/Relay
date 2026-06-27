package com.dustailabs.relay.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaValidatorTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private final SchemaValidator validator = new SchemaValidator();

	private JsonNode schema;

	@BeforeEach
	void setUp() throws Exception {
		schema = mapper.readTree("""
				{
				  "type": "object",
				  "required": ["category", "priority"],
				  "properties": {
				    "category": { "type": "string", "enum": ["billing", "technical", "general"] },
				    "priority": { "type": "integer", "minimum": 1, "maximum": 5 }
				  }
				}
				""");
	}

	@Test
	void validDataPasses() throws Exception {
		JsonNode data = mapper.readTree("{\"category\": \"billing\", \"priority\": 3}");
		ValidationResult result = validator.validate(data, schema);
		assertThat(result.valid()).isTrue();
		assertThat(result.errors()).isEmpty();
	}

	@Test
	void missingRequiredFieldFails() throws Exception {
		JsonNode data = mapper.readTree("{\"category\": \"billing\"}");
		ValidationResult result = validator.validate(data, schema);
		assertThat(result.valid()).isFalse();
		assertThat(result.errors()).isNotEmpty();
	}

	@Test
	void outOfEnumValueFails() throws Exception {
		JsonNode data = mapper.readTree("{\"category\": \"cooking\", \"priority\": 1}");
		ValidationResult result = validator.validate(data, schema);
		assertThat(result.valid()).isFalse();
	}

	@Test
	void outOfRangeNumberFails() throws Exception {
		JsonNode data = mapper.readTree("{\"category\": \"billing\", \"priority\": 99}");
		ValidationResult result = validator.validate(data, schema);
		assertThat(result.valid()).isFalse();
	}

	@Test
	void retryMessageListsEachErrorAsABullet() {
		String message = SchemaValidator.buildRetryMessage(java.util.List.of("missing field x", "wrong type for y"));
		assertThat(message).contains("missing field x");
		assertThat(message).contains("wrong type for y");
		assertThat(message).contains("JSON only");
	}
}
