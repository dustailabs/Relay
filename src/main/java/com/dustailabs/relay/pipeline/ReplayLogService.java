package com.dustailabs.relay.pipeline;

import com.dustailabs.relay.config.RelayProperties;
import com.dustailabs.relay.model.IncomingEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Records events that exhausted their classification retries, and lets an
 * operator (or a scheduled job) replay them later — e.g. after fixing a
 * schema, adjusting a prompt, or once a transient Claude API error clears.
 *
 * Deliberately in-memory for this reference build; swap the backing map for
 * a database table behind the same methods for a durable replay log.
 */
@Service
public class ReplayLogService {

	private static final Logger log = LoggerFactory.getLogger(ReplayLogService.class);

	public record ReplayEntry(IncomingEvent event, List<String> errors, int attempts, Instant failedAt) {
	}

	private final Map<String, ReplayEntry> failedEvents = new ConcurrentHashMap<>();
	private final KafkaTemplate<String, String> kafkaTemplate;
	private final RelayProperties properties;
	private final ObjectMapper mapper;

	public ReplayLogService(KafkaTemplate<String, String> kafkaTemplate, RelayProperties properties, ObjectMapper mapper) {
		this.kafkaTemplate = kafkaTemplate;
		this.properties = properties;
		this.mapper = mapper;
	}

	public void record(IncomingEvent event, List<String> errors, int attempts) {
		failedEvents.put(event.id(), new ReplayEntry(event, errors, attempts, Instant.now()));
		log.warn("Recorded event {} in replay log after {} attempts", event.id(), attempts);
	}

	public Collection<ReplayEntry> list() {
		return failedEvents.values();
	}

	public Optional<ReplayEntry> get(String eventId) {
		return Optional.ofNullable(failedEvents.get(eventId));
	}

	/**
	 * Re-publish a previously failed event back onto the incoming-events
	 * topic so it runs through classification again, and remove it from
	 * the replay log on successful re-publish.
	 */
	public boolean replay(String eventId) {
		ReplayEntry entry = failedEvents.get(eventId);
		if (entry == null) {
			return false;
		}
		try {
			String payload = mapper.writeValueAsString(entry.event());
			kafkaTemplate.send(properties.getTopics().getIncoming(), entry.event().id(), payload);
			failedEvents.remove(eventId);
			log.info("Replayed event {} back onto {}", eventId, properties.getTopics().getIncoming());
			return true;
		} catch (Exception ex) {
			log.error("Failed to replay event {}: {}", eventId, ex.getMessage());
			return false;
		}
	}
}
