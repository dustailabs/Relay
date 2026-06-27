![Relay — event-driven LLM automation on Kafka](docs/banner.svg)

# Relay

[![CI](https://github.com/dustailabs/Relay/actions/workflows/ci.yml/badge.svg)](https://github.com/dustailabs/Relay/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-5EEAD4)](LICENSE)
[![Built with Java](https://img.shields.io/badge/built%20with-Java%2021-ED8B00)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/framework-Spring%20Boot%203-6DB33F)](https://spring.io/projects/spring-boot)
[![Kafka](https://img.shields.io/badge/messaging-Kafka-231F20)](https://kafka.apache.org/)

**Event-driven LLM automation, built on the stack enterprises actually
run on.**

Relay consumes events off a Kafka topic, sends each one to Claude for
classification/extraction, validates the response against a JSON Schema,
and retries with a corrective message if it doesn't validate. Anything
that validates gets published to an actions topic; anything that doesn't,
after retries, lands in a **replay log** — inspectable and re-playable via
a small REST API — instead of failing silently or blocking the topic.

Built by [Dust AI Labs](https://github.com/dustailabs) as the high-code,
enterprise-infrastructure counterpart to
[Sluice](https://github.com/dustailabs/Sluice) (the same idea as a
low-code n8n node): same validate-and-retry principle, different end of
the build-vs-buy spectrum — Spring Boot, Kafka, and Java, the stack most
mid-size and enterprise platform teams are already standardized on.

---

## How it works

```
incoming-events (Kafka)
        │
        ▼
┌─────────────────────┐
│    EventConsumer      │  @KafkaListener
└─────────────────────┘
        │
        ▼
┌──────────────────────────┐
│ EventClassificationService │  call Claude → parse → validate (JSON Schema)
└──────────────────────────┘
        │
   ┌────┴────┐
   │ valid?  │
   └────┬────┘
   yes  │   no → retry with corrective message, up to relay.classification.max-retries
        │            │
        ▼            ▼ (retries exhausted)
   actions (Kafka)   ReplayLogService
                        │
                        ▼
                 GET/POST /api/replay  (inspect + replay)
```

Same principle Cairn applies to citations and Sluice applies to its node
output: a response that doesn't validate is never passed downstream as
if it were good data — it's logged with exactly what was wrong, and
recoverable.

## Project structure

```
config/      — RelayProperties (typed config), AppConfig (RestClient + ObjectMapper beans)
model/       — IncomingEvent, ChatMessage, ClassificationOutcome, ActionEnvelope (all records)
llm/         — ClaudeClient (interface, mocked in tests), AnthropicClaudeClient (the only
               class that calls the network), ClaudeResponseParser (framework-free, tested standalone)
validation/  — SchemaValidator (networknt json-schema-validator) + retry-message builder
pipeline/    — EventClassificationService (the retry loop), ReplayLogService (record/list/replay)
kafka/       — EventConsumer (@KafkaListener, routes to actions or the replay log)
web/         — ReplayController (GET/POST /api/replay)
```

## Running it locally

Requires JDK 21, Maven, and a Kafka broker:

```bash
docker run -d -p 9092:9092 apache/kafka:latest

export ANTHROPIC_API_KEY=sk-ant-...
export KAFKA_BOOTSTRAP_SERVERS=localhost:9092
mvn spring-boot:run
```

Publish an event onto `incoming-events` (see
[`CONTRIBUTING.md`](CONTRIBUTING.md) for a ready-to-paste example) and
watch it land on `actions` if it validates, or check `GET /api/replay`
if it doesn't.

## Testing

```bash
mvn test
```

All tests run fully offline. `ClaudeClient` — the only interface that
touches the network — is mocked with Mockito everywhere the
classification loop is tested, so the retry/validation behavior is
exercised without ever calling Anthropic's API. `KafkaTemplate` is
mocked in the consumer and replay-log tests, so nothing here needs a
running broker either. `ClaudeResponseParser` is plain Java with zero
Spring dependency, tested directly the same way Cairn's `parsing.py` and
Sluice's `validation.ts` are.

> This repo's CI is the actual build verification: Maven Central isn't
> reachable from every development sandbox, so the GitHub Actions
> workflow (full internet access) is what confirms `mvn verify` passes.

## Extending Relay

- **A different LLM provider**: `AnthropicClaudeClient` is the only class
  that calls a real model — see [`CONTRIBUTING.md`](CONTRIBUTING.md).
- **A durable replay log**: swap `ReplayLogService`'s in-memory map for a
  database-backed repository behind the same four methods.
- **A new event type**: just give it a schema and a system prompt — the
  classification service is schema-driven, not type-driven.

## License

MIT — see [LICENSE](LICENSE).

---

## About Dust AI Labs

Dust AI Labs is an AI engineering consultancy. We architect, build, and ship
production GenAI systems — agentic pipelines, retrieval-augmented knowledge
platforms, and LLM-driven automation — for FinTech, Healthcare, E-Commerce,
LegalTech, and Enterprise SaaS clients. Every engagement is built end-to-end
by a single senior practitioner: no offshoring, no junior pass-through.

Relay is one of several open-source reference builds — see the [full profile, case studies, and engagement models →](https://github.com/dustailabs)

**Get in touch:** <dustailabs@proton.me> · [book a discovery call](https://calendly.com/dustailabs-proton)
