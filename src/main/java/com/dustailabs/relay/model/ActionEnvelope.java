package com.dustailabs.relay.model;

import com.fasterxml.jackson.databind.JsonNode;

public record ActionEnvelope(String eventId, String eventType, JsonNode payload, long producedAtEpochMillis) {

	public static ActionEnvelope of(IncomingEvent event, JsonNode payload) {
		return new ActionEnvelope(event.id(), event.type(), payload, System.currentTimeMillis());
	}
}
