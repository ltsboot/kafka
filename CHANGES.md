# ltsboot changes

## 2.8.11.1 (unreleased)

All files changed relative to the base tag `v2.8.11` are listed here.

### Changed files

| File | Change | CVE/Issue |
|---|---|---|
| gradle.properties, settings.gradle, build.gradle, publish-maven.gradle | Fork version `2.8.11.1`, parameterizable `-PltsGroupId` (default `org.springframework.kafka`, ADR-002/ADR-016), remove unreachable `repo.spring.io`/artifactory/asciidoctor/ge plugins and auto copyright-rewriting task so builds close cleanly in Docker | ADR-016 |
| src/checkstyle/checkstyle.xml, src/checkstyle/checkstyle-header.txt | Accept optional `Modifications Copyright ... the ltsboot contributors.` line and new ltsboot files in Checkstyle header rule | ADR-016 |
| .ltsboot-base, NOTICE, CHANGES.md | Base tag marker for `mark-modified.sh`, ltsboot modification/non-affiliation `NOTICE`, changelog | ADR-016 |
| spring-kafka/src/main/java/org/springframework/kafka/support/DefaultKafkaHeaderMapper.java | Require exact package match in `trusted()` (drop `startsWith(trustedPackage + ".")` subpackage match) and update `addTrustedPackages` javadoc (backport of upstream `bd3cca108d`) | CVE-2026-41731 |
| spring-kafka/src/test/java/org/springframework/kafka/support/DefaultKafkaHeaderMapperTests.java | Regression tests verifying subpackages of default and user-added trusted packages are not trusted transitively while exact package matches continue to work | CVE-2026-41731 |
| spring-kafka/src/main/java/org/springframework/kafka/support/DefaultKafkaHeaderMapper.java | Iteratively normalize JVM (`[L...;`), source-form (`[]`), and mixed array descriptors (capped at `MAX_ARRAY_DIMENSIONS = 255`) in `trusted()` and unconditionally deny `java.net.InetAddress`, `java.net.Inet4Address`, `java.net.Inet6Address`, and `java.net.InetSocketAddress` (and arrays of them) via `UNTRUSTED_TYPES`, even when `java.net` or `*` is trusted (backport of upstream `8168568641` + `bd1c9ba03` array normalization) | CVE-2026-59278 |
| spring-kafka/src/test/java/org/springframework/kafka/support/DefaultKafkaHeaderMapperTests.java | Regression tests verifying network-side-effect `java.net` types and their JVM, source-form (`[]`), and mixed arrays are returned as `NonTrustedHeaderType` (including with `*`), dimension cap at 255, while benign arrays like `URI[]`/`URI[][]` remain trusted | CVE-2026-59278 |

### Behaviour changes

- **CVE-2026-41731**: `DefaultKafkaHeaderMapper` now matches `trustedPackages` by **exact package name only** — subpackages are no longer trusted transitively (for example, trusting `java.util` or `com.acme` no longer trusts `java.util.concurrent` or `com.acme.events`). Applications whose JSON-mapped headers contain classes from subpackages of previously trusted packages must register those subpackages explicitly via `addTrustedPackages(...)` (wildcard `addTrustedPackages("*")` is unchanged). Classes in non-trusted packages are returned as `NonTrustedHeaderType`.
- **CVE-2026-59278**: `DefaultKafkaHeaderMapper` no longer trusts `java.net.InetAddress`, `java.net.Inet4Address`, `java.net.Inet6Address`, or `java.net.InetSocketAddress` (or arrays of any dimension of these types), even though `java.net` remains in the default trusted packages and even when `addTrustedPackages("*")` is configured. Inbound headers declaring these types are returned as `NonTrustedHeaderType` to prevent DNS lookup / SSRF side effects during Jackson deserialization. Other `java.net` types such as `java.net.URI` (and multi-dimensional arrays of trusted types) continue to be trusted.
