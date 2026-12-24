# Spring Multi HTTP Domain

本專案採用 [MIT License](LICENSE)。

[English](README.en.md) · 繁體中文

讓 Spring Boot MVC Controller 依請求的網域（Host）選擇路由，並擷取子網域參數。套件沿用 Spring MVC 的 `@GetMapping` 等註解，不修改 Spring Security 的驗證與授權設定。

## 支援版本

- Java 17 以上、Servlet 版 Spring MVC
- Spring Boot 3.x 與 4.x；CI 以 Boot 3.0.13、3.5.16、4.0.11、4.1.4、4.2.1 驗證
- Boot 4 專案請加入 `spring-boot-starter-webmvc`

## 安裝

以下依賴範例中的 `vX.Y.Z` 請換成 [最新發布版本](https://github.com/hatchlane/spring-multi-http-domain/releases/latest) 的標籤。發布新版本只需推送新的標籤，不必修改 YAML 或本文件。

公開版透過 JitPack 提供。Gradle 專案在 `settings.gradle` 加入 repository：

```groovy
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

在應用程式的 `build.gradle` 加入：

```groovy
dependencies {
    implementation 'com.github.hatchlane:spring-multi-http-domain:vX.Y.Z'
}
```

Maven 專案在 `pom.xml` 加入：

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

JitPack 的 `com.github.hatchlane` 來自 GitHub 組織名稱。本機建置的 Maven group 是 `io.hatchlane`；本機與 JitPack 的座標不同。

## 使用方式

在 Controller 上宣告網域模式，並用 `@HostVariable` 讀取 `{tenant}`：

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

`application.yml`：

```yaml
app:
  domains:
    tenant: ${TENANT_DOMAIN_PATTERN}
```

部署時將 `TENANT_DOMAIN_PATTERN` 設為 `{tenant}.example.com`。請求 `shop.example.com/users` 會進入上述方法，`tenant` 為 `shop`。設定缺少或網域模式無效時，應用程式會在啟動時報錯；變更設定後需重新啟動。

也可以寫固定網域，例如 `@HttpHostMapping("admin.example.com")`。相同路徑下，固定網域優先於帶參數網域；未標記 `@HttpHostMapping` 的路由可作為其他網域的預設路由。註解可放在 Controller 類別或方法上，方法上的設定優先。

網域模式只接受 Host，不含協定、連接埠或路徑。`{name}` 只對應一段網域標籤；套件不處理 DNS 或 TLS 憑證。

已在 `v0.1.0` 使用 `@DomainMapping`、`@DomainVariable` 的程式仍可運作；新程式建議使用 `@HttpHostMapping`、`@HostVariable`。`@HttpHostMapping` 可放在類別或方法上，和 `@RestController` 的用途不同。

## 選用的資料庫動態網域

租戶使用 `aa.com`、`bb.com` 等自有網域時，可以提供 `DynamicHostResolver` Bean，並在 Controller 標記 `@HttpHostMapping(dynamic = true)`。套件會把正規化後的小寫 ASCII Host 傳給 Resolver；找不到綁定時回傳 `Optional.empty()`，找到時回傳可由 `@HostVariable` 讀取的欄位。下例的 `TenantDomainRepository` 及資料表由應用程式自行實作：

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

本套件預設不連接資料庫。網域綁定變更後，下一個請求即可使用，不必重新啟動；Resolver 每個請求只執行一次。若需要跨請求快取及失效機制，請在應用程式的資料存取層設定。固定網域路由優先於動態路由，未標記網域的路由作為後備。標記 `dynamic = true` 卻未提供 `DynamicHostResolver` Bean 時，應用程式會在啟動時失敗。接受租戶自訂網域前，請先驗證網域所有權。

動態 Host 解析發生在 Spring Security Filter 之後的 MVC 路由階段。若授權也依租戶而異，請讓 Security 設定在 MVC 路由之前也能取得租戶解析結果。

## Spring Security 與反向代理

套件不註冊或修改 `SecurityFilterChain`。原有的路徑驗證規則照常執行；若不同網域需要不同授權規則，請在應用程式的 Security 設定中明確處理 Host。若服務位於反向代理後方，請只信任代理設定並清理過的 `Forwarded`／`X-Forwarded-*` 標頭。

## 開發與發布

Maven 與 Gradle 都使用 Spotless 檢查相同的 Java 格式，包含 Boot 4 相容測試。執行 `mvn spotless:check` 或 `bash gradlew spotlessCheck` 可單獨檢查；執行 `mvn spotless:apply` 或 `bash gradlew spotlessApply` 可自動修正。CI 的 Maven `verify` 和 Gradle `build` 也會執行格式檢查。

執行 `mvn verify` 或 `bash gradlew build`（Windows：`gradlew.bat build`）。`compatibility/boot4` 會以實際的 Boot 4 應用程式驗證套件。PR 指向 `main` 時，[CI](.github/workflows/ci.yml) 會以 Maven 和 Gradle 測試 Boot 3 與 4；[主分支規則](scripts/enable-main-ruleset.sh)可要求檢查通過後才能合併。

維護者推送 `vX.Y.Z` tag 後，[發布流程](.github/workflows/release.yml)會重新測試、確認 JitPack 的 POM 和 JAR，然後建立 GitHub Release。已發布的 tag 不應移動；修正請建立新版本。
