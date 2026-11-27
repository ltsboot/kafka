# ltsboot changes

## 2.8.11.1 (unreleased)

All files changed relative to the base tag `v2.8.11` are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| gradle.properties, settings.gradle, build.gradle, publish-maven.gradle | Fork version `2.8.11.1`, parameterizable `-PltsGroupId` (default `org.springframework.kafka`, ADR-002/ADR-016), remove unreachable `repo.spring.io`/artifactory/asciidoctor/ge plugins and auto copyright-rewriting task so builds close cleanly in Docker | ADR-016 |
| src/checkstyle/checkstyle.xml, src/checkstyle/checkstyle-header.txt | Accept optional `Modifications Copyright ... the ltsboot contributors.` line and new ltsboot files in Checkstyle header rule | ADR-016 |
| .ltsboot-base, NOTICE, CHANGES.md | Base tag marker for `mark-modified.sh`, ltsboot modification/non-affiliation `NOTICE`, changelog | ADR-016 |
| spring-kafka/src/main/java/org/springframework/kafka/support/serializer/DelegatingDeserializer.java | Do not cache failed `trySerdes()` lookups in `delegates` map and catch `IllegalArgumentException` from `Serdes.serdeFrom()` so unknown/non-Serdes selector headers fall back to raw bytes without unbounded heap growth | CVE-2026-41726 |
| spring-kafka/src/test/java/org/springframework/kafka/support/serializer/DelegatingSerializationTests.java | Add regression tests for unknown selector headers not growing `delegates` map and non-Serdes class names falling back to raw input | CVE-2026-41726 |
