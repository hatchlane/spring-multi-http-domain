# Spring Multi HTTP Domain

Licensed under the [MIT License](LICENSE).

English · [繁體中文](README.md)

Route Spring Boot MVC controllers by the request host and capture subdomain parameters. The library keeps standard Spring MVC mappings such as `@GetMapping` and does not change Spring Security authentication or authorization.

## Requirements

- Java 17 or newer and Servlet based Spring MVC
- Spring Boot 3.x or 4.x; CI verifies Boot 3.0.13, 3.5.16, 4.0.11, 4.1.4, and 4.2.1
- Add `spring-boot-starter-webmvc` to Spring Boot 4 applications

## Install

Replace `vX.Y.Z` in the dependency examples with the tag from the [latest release](https://github.com/hatchlane/spring-multi-http-domain/releases/latest). Publishing a new version only requires pushing a new tag; no YAML or README edit is needed.

Public releases are available through JitPack. Add the repository to a Gradle project's `settings.gradle`:

```groovy
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

Add the dependency to the application's `build.gradle`:

```groovy
dependencies {
    implementation 'com.github.hatchlane:spring-multi-http-domain:vX.Y.Z'
}
```

For Maven, add these entries to `pom.xml`:

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependencies>
  <dependency>
    <groupId>com.github.hatchlane</groupId>
    <artifactId>spring-multi-http-domain</artifactId>
    <version>vX.Y.Z</version>
  </dependency>
</dependencies>
```

JitPack derives `com.github.hatchlane` from the GitHub organization. Local builds use the Maven group `io.hatchlane`, so local and JitPack coordinates differ.

## Usage

Put a domain pattern on a controller and bind `{tenant}` with `@HostVariable`:

```java
import io.hatchlane.http.domainrouting.HttpHostMapping;
import io.hatchlane.http.domainrouting.HostVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@HttpHostMapping("${app.domains.tenant}")
public class TenantController {
    @GetMapping("/users")
    public String users(@HostVariable("tenant") String tenant) {
        return tenant;
    }
}
```

In `application.yml`:

```yaml
app:
  domains:
    tenant: ${TENANT_DOMAIN_PATTERN}
```

Set `TENANT_DOMAIN_PATTERN` to `{tenant}.example.com` in the deployment environment. A request to `shop.example.com/users` reaches the method above with `tenant` set to `shop`. A missing property or invalid pattern fails application startup. Restart the application after changing the configuration.

An exact host works too, for example `@HttpHostMapping("admin.example.com")`. For the same path, an exact host wins over a parameterized host; a mapping without `@HttpHostMapping` serves as a fallback for other hosts. The annotation can be placed on a controller class or method, and the method value takes precedence.

Patterns contain only a host, without a scheme, port, or path. Each `{name}` captures one DNS label. This library does not manage DNS or TLS certificates.

Existing applications using `@DomainMapping` and `@DomainVariable` from `v0.1.0` continue to work. New code should use `@HttpHostMapping` and `@HostVariable`. `@HttpHostMapping` can be placed on a class or method; it serves a different purpose from `@RestController`.

## Optional database managed domains

For tenant owned domains such as `aa.com` and `bb.com`, provide a `DynamicHostResolver` bean and opt in on the controller. The library passes a normalized lowercase ASCII host to the resolver. Return `Optional.empty()` when the host is unknown; return a map of values to expose through `@HostVariable` when it belongs to a tenant. For example, adapt this lookup to your application's repository and tenant model:

```java
import io.hatchlane.http.domainrouting.DynamicHostResolver;
import io.hatchlane.http.domainrouting.HostVariable;
import io.hatchlane.http.domainrouting.HttpHostMapping;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class TenantDomainRoutingConfig {
    @Bean
    DynamicHostResolver tenantDomains(TenantDomainRepository repository) {
        return host -> repository.findVerifiedByHost(host)
                .map(binding -> Map.of("tenantId", binding.tenantId()));
    }
}

@RestController
@HttpHostMapping(dynamic = true)
class TenantDomainController {
    @GetMapping("/users")
    String users(@HostVariable("tenantId") String tenantId) {
        return tenantId;
    }
}
```

`TenantDomainRepository` and its database schema belong to the application; the starter does not connect to a database by default. Changes to domain bindings take effect on the next request without restarting. The resolver is called once per request; configure database caching and invalidation in your application if needed. A fixed host mapping wins over a dynamic match, while an unannotated mapping is the fallback. Using `dynamic = true` without a `DynamicHostResolver` bean fails application startup. Verify ownership before accepting a tenant's custom domain.

Dynamic host resolution happens during MVC routing, after Spring Security filters. If authorization depends on the tenant, make tenant resolution available to your Security configuration before MVC routing as well.

## Spring Security and reverse proxies

The library does not register or change a `SecurityFilterChain`. Existing path based security rules continue to run. If authorization differs by host, configure that rule explicitly in the application's Security configuration. Behind a reverse proxy, trust only `Forwarded` or `X-Forwarded-*` headers set and sanitized by that proxy.

## Development and releases

Both builds use Spotless to check the same Java formatting, including Boot 4 compatibility tests. Run `mvn spotless:check` or `bash gradlew spotlessCheck` to check formatting. Run `mvn spotless:apply` or `bash gradlew spotlessApply` to fix it. Maven `verify` and Gradle `build` also enforce the check in CI.

Run `mvn verify` or `bash gradlew build` (Windows: `gradlew.bat build`). The `compatibility/boot4` project tests the library in an actual Boot 4 application. For pull requests targeting `main`, [CI](.github/workflows/ci.yml) tests Boot 3 and 4 with Maven and Gradle. The [main branch ruleset](scripts/enable-main-ruleset.sh) can require those checks before merging.

When a maintainer pushes a `vX.Y.Z` tag, the [release workflow](.github/workflows/release.yml) reruns tests, verifies JitPack's POM and JAR, and creates a GitHub Release. Keep published tags immutable and use a new version for fixes.
