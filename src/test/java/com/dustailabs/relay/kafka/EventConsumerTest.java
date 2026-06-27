package com.dustailabs.relay.kafka;

import com.dustailabs.relay.model.ClassificationOutcome;
import com.dustailabs.relay.model.IncomingEvent;
import com.dustailabs.relay.pipeline.EventClassificationService;
import com.dustailabs.relay.pipeline.ReplayLogService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EventConsumerTest {

	private EventClassificationService classificationService;
	private ReplayLogService replayLogService;
	private KafkaTemplate<String, String> kafkaTemplate;
	private EventConsumer consumer;

	private static final String SCHEMA = "{\"type\": \"object\"}";

	@BeforeEach
	void setUp() {
		classificationService = mock(EventClassificationService.class);
		replayLogService = mock(ReplayLogService.class);
		@SuppressWarnings("unchecked")
		KafkaTemplate<String, String> template = mock(KafkaTemplate.class);
		kafkaTemplate = template;

		consumer = new EventConsumer(classificationService, replayLogService, kafkaTemplate, new ObjectMapper(), "actions");
	}

	private IncomingEvent event() {
		return new IncomingEvent("evt-1", "support_ticket", "payload", SCHEMA, "classify");
	}

	@Test
	void publishesToActionsTopicOnSuccess() throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		var data = mapper.readTree("{\"category\": \"billing\"}");
		when(classificationService.classify(any())).thenReturn(ClassificationOutcome.success(data, 1));

		consumer.handle(event());

		verify(kafkaTemplate, times(1)).send(eq("actions"), anyString(), anyString());
		verify(replayLogService, never()).record(any(), any(), org.mockito.ArgumentMatchers.anyInt());
	}

	@Test
	void recordsInReplayLogOnFailure() {
		when(classificationService.classify(any()))
				.thenReturn(ClassificationOutcome.failure(List.of("schema mismatch"), 3));

		consumer.handle(event());

		verify(replayLogService, times(1)).record(any(), eq(List.of("schema mismatch")), eq(3));
		verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
	}
}
