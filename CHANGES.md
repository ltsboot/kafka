# ltsboot changes

## 2.8.11.1 (unreleased)

All files changed relative to the base tag `v2.8.11` are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| gradle.properties, settings.gradle, build.gradle, publish-maven.gradle | Fork version `2.8.11.1`, parameterizable `-PltsGroupId` (default `org.springframework.kafka`, ADR-002/ADR-016), remove unreachable `repo.spring.io`/artifactory/asciidoctor/ge plugins and auto copyright-rewriting task so builds close cleanly in Docker | ADR-016 |
| src/checkstyle/checkstyle.xml, src/checkstyle/checkstyle-header.txt | Accept optional `Modifications Copyright ... the ltsboot contributors.` line and new ltsboot files in Checkstyle header rule | ADR-016 |
| .ltsboot-base, NOTICE, CHANGES.md | Base tag marker for `mark-modified.sh`, ltsboot modification/non-affiliation `NOTICE`, changelog | ADR-016 |
| spring-kafka/src/main/java/org/springframework/kafka/support/serializer/DeserializationExceptionHeader.java | Add package-private `RecordHeader` subclass used to mark locally produced `DeserializationException` headers | CVE-2023-34040 |
| spring-kafka/src/main/java/org/springframework/kafka/support/serializer/SerializationUtils.java | Emit `DeserializationExceptionHeader` in `deserializationException()`; add `getExceptionFromHeader()` and `byteArrayToDeserializationException(LogAccessor, Header)` rejecting foreign headers (`instanceof DeserializationExceptionHeader` guard with `header != null` check from GH-2784) | CVE-2023-34040 |
| spring-kafka/src/main/java/org/springframework/kafka/listener/ListenerUtils.java | Deprecate `getExceptionFromHeader()` (delegate to `SerializationUtils`) and `byteArrayToDeserializationException(LogAccessor, byte[])` | CVE-2023-34040 |
| spring-kafka/src/main/java/org/springframework/kafka/listener/KafkaMessageListenerContainer.java, DeadLetterPublishingRecoverer.java, requestreply/ReplyingKafkaTemplate.java | Call `SerializationUtils.getExceptionFromHeader()` instead of deprecated `ListenerUtils.getExceptionFromHeader()` | CVE-2023-34040 |
| spring-kafka/src/test/java/org/springframework/kafka/{listener/ListenerUtilsTests.java,listener/DeadLetterPublishingRecovererTests.java,listener/ErrorHandlingDeserializerTests.java,listener/adapter/BatchAdapterConversionErrorsTests.java,support/serializer/SerializationTestUtils.java,support/serializer/SerializationUtilsTests.java} | Add regression tests for forged deserialization exception headers (unit + `KafkaMessageListenerContainer` with `checkDeserExWhenKeyNull`/`ValueNull=true` without `ErrorHandlingDeserializer`), update existing tests to use `SerializationTestUtils`/`SerializationUtils` | CVE-2023-34040 |
