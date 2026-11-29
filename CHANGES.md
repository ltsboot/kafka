# ltsboot changes

## 2.8.11.1 (unreleased)

All files changed relative to the base tag `v2.8.11` are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| gradle.properties, settings.gradle, build.gradle, publish-maven.gradle | Fork version `2.8.11.1`, parameterizable `-PltsGroupId` (default `org.springframework.kafka`, ADR-002/ADR-016), remove unreachable `repo.spring.io`/artifactory/asciidoctor/ge plugins and auto copyright-rewriting task so builds close cleanly in Docker | ADR-016 |
| src/checkstyle/checkstyle.xml, src/checkstyle/checkstyle-header.txt | Accept optional `Modifications Copyright ... the ltsboot contributors.` line and new ltsboot files in Checkstyle header rule | ADR-016 |
| .ltsboot-base, NOTICE, CHANGES.md | Base tag marker for `mark-modified.sh`, ltsboot modification/non-affiliation `NOTICE`, changelog | ADR-016 |
| build.gradle, spring-kafka-test/.../EmbeddedKafkaBroker.java, spring-kafka/.../DefaultKafkaProducerFactory.java, spring-kafka/.../CommonDelegatingErrorHandler.java | Adapt `EmbeddedKafkaBroker` and `spring-kafka-test` dependencies (`kafka-server`, `kafka-server-common`, `kafka-server-common:test`, `kafkaVersion=3.9.2`, `zookeeperVersion=3.8.4`) for Apache Kafka 3.9.2 compatibility while keeping reflective fallback to 20-arg `TestUtils.createBrokerConfig` for Kafka 3.0–3.2; implement `Producer.clientInstanceId(Duration)` in `CloseSafeProducer`; replace Java 9 `Map.entry` in `CommonDelegatingErrorHandler#updateClassifier` with Java 8 `Collectors.toMap` and enforce `options.release = 8` on `compileJava`; update reflection/exception assertions in 6 Kafka 3.9 tests and add `EmbeddedKafkaRoundTripTests` | T-6.1.7 / ADR-016 |
| spring-kafka/src/main/java/org/springframework/kafka/support/DefaultKafkaHeaderMapper.java | Require exact package match in `trusted()` (drop `startsWith(trustedPackage + ".")` subpackage match) and update `addTrustedPackages` javadoc (backport of upstream `bd3cca108d`) | CVE-2026-41731 |
| spring-kafka/src/test/java/org/springframework/kafka/support/DefaultKafkaHeaderMapperTests.java | Regression tests verifying subpackages of default and user-added trusted packages are not trusted transitively while exact package matches continue to work | CVE-2026-41731 |

### Behaviour changes

- **Apache Kafka 3.9.2 transaction state exception (`T-6.1.7`):** With `kafka-clients 3.9.2`, attempting an invalid Kafka producer transaction state transition (e.g., aborting from `READY` via `ReactiveKafkaProducerTemplate#transactionManager`) now throws `java.lang.IllegalStateException` instead of `org.apache.kafka.common.KafkaException` (matching upstream `spring-kafka` 3.3+ behavior on Kafka 3.9). Applications catching `KafkaException` specifically around invalid transaction state transitions should also handle `IllegalStateException`.
- **Java 8 compatibility (`CommonDelegatingErrorHandler`):** Replaced upstream `2.8.11`'s accidental Java 9 `Map.entry(...)` call in `CommonDelegatingErrorHandler#updateClassifier` with Java 8 `Collectors.toMap(type -> type, type -> Boolean.TRUE)` and enabled `compileJava.options.release = 8` so `spring-kafka 2.8.11.1` no longer throws `NoSuchMethodError` on JDK 8 when `setErrorHandlers(...)` is called.
- **CVE-2026-41731**: `DefaultKafkaHeaderMapper` now matches `trustedPackages` by **exact package name only** — subpackages are no longer trusted transitively (for example, trusting `java.util` or `com.acme` no longer trusts `java.util.concurrent` or `com.acme.events`). Applications whose JSON-mapped headers contain classes from subpackages of previously trusted packages must register those subpackages explicitly via `addTrustedPackages(...)` (wildcard `addTrustedPackages("*")` is unchanged). Classes in non-trusted packages are returned as `NonTrustedHeaderType`.
