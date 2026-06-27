package com.dustailabs.relay.kafka;

import com.dustailabs.relay.model.ActionEnvelope;
import com.dustailabs.relay.model.ClassificationOutcome;
import com.dustailabs.relay.model.IncomingEvent;
import com.dustailabs.relay.pipeline.EventClassificationService;
import com.dustailabs.relay.pipeline.ReplayLogService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class EventConsumer {

	private static final Logger log = LoggerFactory.getLogger(EventConsumer.class);

	private final EventClassificationService classificationService;
	private final ReplayLogService replayLogService;
	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper mapper;
	private final String actionsTopic;

	public EventConsumer(
			EventClassificationService classificationService,
			ReplayLogService replayLogService,
			KafkaTemplate<String, String> kafkaTemplate,
			ObjectMapper mapper,
			@Value("${relay.topics.actions}") String actionsTopic) {
		this.classificationService = classificationService;
		this.replayLogService = replayLogService;
		this.kafkaTemplate = kafkaTemplate;
		this.mapper = mapper;
		this.actionsTopic = actionsTopic;
	}

	@KafkaListener(topics = "${relay.topics.incoming}")
	public void onMessage(String rawEvent) {
		IncomingEvent event;
		try {
			event = mapper.readValue(rawEvent, IncomingEvent.class);
		} catch (Exception ex) {
			log.error("Discarding unparseable message on incoming-events: {}", ex.getMessage());
			return;
		}
		handle(event);
	}

	/** Split out from {@link #onMessage} so tests can exercise the routing logic directly. */
	public void handle(IncomingEvent event) {
		ClassificationOutcome outcome = classificationService.classify(event);

		if (outcome.success()) {
			ActionEnvelope envelope = ActionEnvelope.of(event, outcome.data());
			publish(envelope);
		} else {
			replayLogService.record(event, outcome.errors(), outcome.attempts());
		}
	}

	private void publish(ActionEnvelope envelope) {
		try {
			String json = mapper.writeValueAsString(envelope);
			kafkaTemplate.send(actionsTopic, envelope.eventId(), json);
		} catch (Exception ex) {
			log.error("Failed to serialize/publish action envelope for event {}: {}", envelope.eventId(), ex.getMessage());
		}
	}
}
