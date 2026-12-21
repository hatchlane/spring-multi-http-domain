# Spring Multi HTTP Domain

Host-based routing for Spring Boot MVC applications. Controllers continue to use Spring MVC mappings, and Spring Security remains responsible for authentication and authorization.

## Requirements

- Java 17+
- Spring Boot 3.x or 4.x, servlet MVC stack

Compatibility checks run with Java 17 against Spring Boot 3.0.13, 3.5.16, 4.0.11, 4.1.4, and 4.2.1 using both Maven and Gradle. Spring Boot 4 applications should include `spring-boot-starter-webmvc`.

## Install

The Maven coordinates are reserved for a future release; this repository does not publish an artifact yet. Build locally with `mvn install`, then add:

```xml
<dependency>
  <groupId>io.hatchlane</groupId>
  <artifactId>spring-multi-http-domain</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Gradle projects can use the same Maven artifact after it has been published:

```groovy
implementation 'io.hatchlane:spring-multi-http-domain:0.1.0-SNAPSHOT'
```

For local development, run `bash gradlew publishToMavenLocal` (on Windows, `gradlew.bat publishToMavenLocal`) before adding that dependency to another Gradle project. That project must include `mavenLocal()` in its repositories.

## JitPack release

Create an empty public GitHub repository at `hatchlane/spring-multi-http-domain`, then push this repository:

```bash
git remote add origin https://github.com/hatchlane/spring-multi-http-domain.git
git push -u origin main
```

After CI passes, create and push a tag on the commit you want to release:

```bash
git tag v0.1.0
git push origin v0.1.0
```

The [release workflow](.github/workflows/release.yml) accepts `vX.Y.Z` tags. It verifies Maven and Gradle builds, requests the tag from JitPack, checks its POM and JAR, then creates a GitHub Release. JitPack builds the tag with Java 17 using `jitpack.yml`. The JitPack coordinates are `com.github.hatchlane:spring-multi-http-domain:v0.1.0`; JitPack derives that group from the GitHub organization, while local builds use `io.hatchlane`. A public repository needs no JitPack access token. Do not move an existing release tag; publish a new version instead.

Gradle consumers add `maven { url 'https://jitpack.io' }` to repositories and:

```groovy
implementation 'com.github.hatchlane:spring-multi-http-domain:v0.1.0'
```

Maven consumers add the JitPack repository and the same group, artifact and version:

```xml
<repository><id>jitpack.io</id><url>https://jitpack.io</url></repository>
```

```xml
<dependency>
  <groupId>com.github.hatchlane</groupId>
  <artifactId>spring-multi-http-domain</artifactId>
  <version>v0.1.0</version>
</dependency>
```

## Pull request checks

Pull requests targeting `main` run two CI checks: `maven-verify` and `gradle-build`. Each checks Spring Boot 3 and 4 compatibility. After the first push to GitHub, enable the included branch ruleset with an account that can administer the repository:

```bash
bash scripts/enable-main-ruleset.sh
```

The ruleset requires a pull request and both checks to pass before merging into `main`. It also requires the PR to be current with `main`; it does not require a reviewer approval. The workflow file alone runs checks but cannot block a merge until the GitHub ruleset has been enabled. The script creates or updates only the ruleset named `Require CI before merging`.

## Use

```java
import io.hatchlane.http.domainrouting.DomainMapping;
import io.hatchlane.http.domainrouting.DomainVariable;

@DomainMapping("${app.domains.tenant}")
@RestController
class TenantController {
    @GetMapping("/users")
    String users(@DomainVariable("tenant") String tenant) {
        return tenant;
    }
}
```

```yaml
app:
  domains:
    tenant: ${TENANT_DOMAIN_PATTERN}
```

Set `TENANT_DOMAIN_PATTERN={tenant}.example.com` in the deployment environment. Missing placeholders or invalid patterns fail application startup. `@DomainMapping` works on a controller class or method; a method annotation overrides the class annotation. Exact hosts and `{variable}` labels are supported. The annotation does not include a scheme, port, path, or wildcard spanning multiple labels.

Unannotated routes still work for any host. If a host-specific route and an unannotated route share a path, the host-specific route wins for matching hosts. Changes to domain configuration require an application restart.

This starter does not register or modify a `SecurityFilterChain`. Existing Spring Security rules still apply to requests. If authorization depends on the host, configure that rule explicitly in the application security configuration. Behind a reverse proxy, configure trusted forwarded-header handling at the proxy and application level before relying on the external host.

## Development

Run `mvn test` or `bash gradlew test` (on Windows, `gradlew.bat test`). Use JDK 17+. The `compatibility/boot4` project verifies that the published starter works inside an actual Spring Boot 4 application; install the root artifact locally before running it on its own.
