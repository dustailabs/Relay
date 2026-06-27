# Contributing to Relay

Relay is a reference build maintained by [Dust AI Labs](https://github.com/dustailabs).

## Setup

Requires JDK 21 and Maven.

```bash
mvn clean install
```

## Running tests

```bash
mvn test
```

All tests run fully offline — no `ANTHROPIC_API_KEY`, Kafka broker, or
network access required. `ClaudeClient` (the only interface that touches
the network) is mocked with Mockito in every test that exercises the
classification loop, and `KafkaTemplate` is mocked in `EventConsumer`/
`ReplayLogService` tests so nothing here needs a running broker.

## Running it locally

You'll need a Kafka broker (e.g. via `docker run -p 9092:9092 apache/kafka`)
and an `ANTHROPIC_API_KEY`:

```bash
export ANTHROPIC_API_KEY=sk-ant-...
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
mvn spring-boot:run
```

Publish a test event:

```bash
echo '{"id":"evt-1","type":"support_ticket","payload":"I was charged twice for my subscription","schema":"{\"type\":\"object\",\"required\":[\"category\",\"priority\"],\"properties\":{\"category\":{\"type\":\"string\",\"enum\":[\"billing\",\"technical\",\"general\"]},\"priority\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":5}}}","systemPrompt":"Classify this support ticket."}' \
  | kafka-console-producer.sh --topic incoming-events --bootstrap-server localhost:9092
```

Check `GET /api/replay` for anything that failed validation, and
`POST /api/replay/{eventId}` to re-publish it.

## Extending Relay

- **A different LLM provider**: `AnthropicClaudeClient` is the only class
  that calls a real model — implement `ClaudeClient` against a different
  provider and swap the `@Component` bean.
- **A durable replay log**: `ReplayLogService` is in-memory by design for
  this reference build. Swap the backing `Map` for a database-backed
  repository behind the same `record`/`list`/`get`/`replay` methods.
- **A new event type**: add the schema/system prompt to whatever produces
  events onto `incoming-events` — `EventClassificationService` doesn't
  need to know about event types, only schemas.
