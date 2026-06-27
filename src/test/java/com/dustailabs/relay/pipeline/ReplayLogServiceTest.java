package com.dustailabs.relay.pipeline;

import com.dustailabs.relay.config.RelayProperties;
import com.dustailabs.relay.model.IncomingEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class ReplayLogServiceTest {

	private KafkaTemplate<String, String> kafkaTemplate;
	private ReplayLogService service;

	private static final String SCHEMA = "{\"type\": \"object\"}";

	@BeforeEach
	void setUp() {
		@SuppressWarnings("unchecked")
		KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
		kafkaTemplate = template;

		RelayProperties properties = new RelayProperties();
		properties.getTopics().setIncoming("incoming-events");

		service = new ReplayLogService(kafkaTemplate, properties, new ObjectMapper());
	}

	private IncomingEvent event(String id) {
		return new IncomingEvent(id, "support_ticket", "payload", SCHEMA, "classify");
	}

	@Test
	void recordedEventAppearsInList() {
		service.record(event("evt-1"), List.of("bad schema"), 3);
		assertThat(service.list()).hasSize(1);
		assertThat(service.get("evt-1")).isPresent();
	}

	@Test
	void getReturnsEmptyForUnknownEvent() {
		assertThat(service.get("does-not-exist")).isEmpty();
	}

	@Test
	void replayRepublishesAndRemovesFromLog() {
		service.record(event("evt-1"), List.of("bad schema"), 3);

		boolean replayed = service.replay("evt-1");

		assertThat(replayed).isTrue();
		assertThat(service.get("evt-1")).isEmpty();
		verify(kafkaTemplate, times(1)).send(org.mockito.ArgumentMatchers.eq("incoming-events"), anyString(), anyString());
	}

	@Test
	void replayingUnknownEventReturnsFalse() {
		boolean replayed = service.replay("does-not-exist");
		assertThat(replayed).isFalse();
	}
}
