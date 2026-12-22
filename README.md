# Spring Multi HTTP Domain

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

網域模式只接受 Host，不含協定、連接埠或路徑。`{name}` 只對應一段網域標籤；套件不處理 DNS、TLS 憑證或租戶資料查詢。

已在 `v0.1.0` 使用 `@DomainMapping`、`@DomainVariable` 的程式仍可運作；新程式建議使用 `@HttpHostMapping`、`@HostVariable`。`@HttpHostMapping` 可放在類別或方法上，和 `@RestController` 的用途不同。

## Spring Security 與反向代理

套件不註冊或修改 `SecurityFilterChain`。原有的路徑驗證規則照常執行；若不同網域需要不同授權規則，請在應用程式的 Security 設定中明確處理 Host。若服務位於反向代理後方，請只信任代理設定並清理過的 `Forwarded`／`X-Forwarded-*` 標頭。

## 開發與發布

執行 `mvn verify` 或 `bash gradlew build`（Windows：`gradlew.bat build`）。`compatibility/boot4` 會以實際的 Boot 4 應用程式驗證套件。PR 指向 `main` 時，[CI](.github/workflows/ci.yml) 會以 Maven 和 Gradle 測試 Boot 3 與 4；[主分支規則](scripts/enable-main-ruleset.sh)可要求檢查通過後才能合併。

維護者推送 `vX.Y.Z` tag 後，[發布流程](.github/workflows/release.yml)會重新測試、確認 JitPack 的 POM 和 JAR，然後建立 GitHub Release。已發布的 tag 不應移動；修正請建立新版本。
