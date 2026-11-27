# ltsboot changes

## 2.8.11.1 (unreleased)

All files changed relative to the base tag `v2.8.11` are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| gradle.properties, settings.gradle, build.gradle, publish-maven.gradle | Fork version `2.8.11.1`, parameterizable `-PltsGroupId` (default `org.springframework.kafka`, ADR-002/ADR-016), remove unreachable `repo.spring.io`/artifactory/asciidoctor/ge plugins and auto copyright-rewriting task so builds close cleanly in Docker | ADR-016 |
| src/checkstyle/checkstyle.xml, src/checkstyle/checkstyle-header.txt | Accept optional `Modifications Copyright ... the ltsboot contributors.` line and new ltsboot files in Checkstyle header rule | ADR-016 |
| .ltsboot-base, NOTICE, CHANGES.md | Base tag marker for `mark-modified.sh`, ltsboot modification/non-affiliation `NOTICE`, changelog | ADR-016 |
| spring-kafka/src/main/java/org/springframework/kafka/retrytopic/DeadLetterPublishingRecovererFactory.java, spring-kafka/src/main/java/org/springframework/kafka/listener/adapter/KafkaBackoffAwareMessageListenerAdapter.java | Decode legacy 1-byte `retry_topic-attempts` header as unsigned, clamp decoded attempts to `[1, Short.MAX_VALUE]` (defaulting invalid/out-of-range/null values to `1`), and ignore `retry_topic-backoff-timestamp` headers that are negative or imply a pause exceeding 1 day (`MAX_BACKOFF_MS`) | CVE-2026-41727 |

### Behaviour changes

- **CVE-2026-41727:** `DeadLetterPublishingRecovererFactory#getAttempts` now decodes legacy 1-byte `retry_topic-attempts` headers as unsigned (`0..255`) and resets out-of-range (`< 1` or `> Short.MAX_VALUE`) or null/malformed values to `1`. `KafkaBackoffAwareMessageListenerAdapter#maybeGetBackoffTimestamp` now ignores `retry_topic-backoff-timestamp` values that are negative (preventing signed-64-bit subtraction underflow) or whose implied pause exceeds 24 hours (`Duration.ofDays(1)`), proceeding directly to the delegate listener.
