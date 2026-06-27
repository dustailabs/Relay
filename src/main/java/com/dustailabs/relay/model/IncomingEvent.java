package com.dustailabs.relay.model;

/**
 * An event read off the incoming-events topic.
 *
 * @param id          unique id, used as the replay-log key
 * @param type        logical event type (e.g. "support_ticket", "lead")
 * @param payload     raw text/JSON content to hand to Claude
 * @param schema      JSON Schema (as a JSON string) the extracted output must satisfy
 * @param systemPrompt instructions describing the extraction/classification task
 */
public record IncomingEvent(String id, String type, String payload, String schema, String systemPrompt) {
}
