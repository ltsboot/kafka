# ltsboot changes

## 2.8.11.1 (unreleased)

All files changed relative to the base tag `v2.8.11` are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| gradle.properties, settings.gradle, build.gradle, publish-maven.gradle | Fork version `2.8.11.1`, parameterizable `-PltsGroupId` (default `org.springframework.kafka`, ADR-002/ADR-016), remove unreachable `repo.spring.io`/artifactory/asciidoctor/ge plugins and auto copyright-rewriting task so builds close cleanly in Docker | ADR-016 |
| src/checkstyle/checkstyle.xml, src/checkstyle/checkstyle-header.txt | Accept optional `Modifications Copyright ... the ltsboot contributors.` line and new ltsboot files in Checkstyle header rule | ADR-016 |
| .ltsboot-base, NOTICE, CHANGES.md | Base tag marker for `mark-modified.sh`, ltsboot modification/non-affiliation `NOTICE`, changelog | ADR-016 |
