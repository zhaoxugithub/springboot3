# AGENTS.md

Multi-module Maven educational repo: 20 independent Spring Boot 3.4.0 demo modules (`boot3-01-demo` … `boot3-20-rocketmq`). Root `pom.xml` is an aggregator only (module list + Java 21 compiler plugin). Each submodule has its own `spring-boot-starter-parent:3.4.0` parent and is independently runnable.

A detailed module map lives in `CLAUDE.md` — but several of its claims are stale (corrections below). Trust the POMs and source over prose.

## Build & run

```bash
# Build all (reactor resolves inter-module deps automatically)
mvn -f pom.xml clean install

# Run one module
mvn -f boot3-01-demo/pom.xml spring-boot:run

# Single test class / method
mvn -f boot3-01-demo/pom.xml test -Dtest=ClassName
mvn -f boot3-01-demo/pom.xml test -Dtest=ClassName#methodName
```

- No Maven wrapper (`mvnw` is gitignored). Use system `mvn` (3.9.x) with JDK 21.
- **Inter-module dependency exception:** `boot3-06-features` and `boot3-10-crud` depend on `boot3-08-robot-starter:0.0.1-SNAPSHOT`. Building either module alone requires `mvn -f boot3-08-robot-starter/pom.xml install` first (or build from root). `CLAUDE.md`'s "zero inter-module dependencies" claim is wrong.
- `boot3-08-robot-starter` is a library (no main class); its `spring-boot-maven-plugin` repackage is a no-op, so the installed jar is a plain library jar — safe to depend on.

## Java version

All modules target Java 21 **except** `boot3-18-mybatis-plus`, which declares `<java.version>19</java.version>` (compiles fine under a JDK 21 toolchain via `maven.compiler.release`). Don't "fix" it to 21 without checking intent.

## Tests are smoke tests, not unit tests

Every `src/test` contains only `@SpringBootTest` `contextLoads()`-style tests. They boot the full application context, so they **fail without the external infrastructure** the module points at (MySQL, Redis, Kafka, MongoDB). Running `mvn test` across the repo is not a meaningful verification step; prefer compiling (`mvn compile`) or running the specific app.

## External infrastructure (hardcoded addresses)

These modules will not start (or their tests will fail) without reachable services. Addresses are hardcoded in `application.properties`/`application.yml`:

| Module | Needs | Address |
|---|---|---|
| `boot3-05-ssm` | MySQL | `localhost:3306/test`; `DistributedLockTest` also requires `src/main/resources/sql/distributed_lock.sql` applied first |
| `boot3-18-mybatis-plus` | MySQL | `localhost:3306/demo` |
| `boot3-09-redis` | Redis | `192.168.31.93:6379` (client switched to **jedis**, not Lettuce) |
| `boot3-12-message` | Kafka | `192.168.1.151:9092` |
| `boot3-17-webflux` | MongoDB (reactive) | `1.15.149.196:27017` |
| `boot3-19-samples` | MySQL + Redis | `192.168.150.151`; perf test needs 8M-row table from `src/main/resources/sql/perf_test_init.sql` |
| `boot3-20-rocketmq` | RocketMQ | **broken config**: `name-server: 192.168.3` is an incomplete address; module won't connect as-is |
| `boot3-11-rpc` | Internet + Aliyun app code | calls `*.alicloudapi.com`; app code hardcoded in `application.properties` |

## Module-specific quirks

- **`boot3-17-webflux` runs as a servlet app, not reactive.** It has both `spring-boot-starter-web` and `spring-boot-starter-webflux` on the classpath, so Boot deduces `WebApplicationType.SERVLET`. The `RouterFunction` beans in `com.serendipity.config.AllRouters` are inert at runtime. Also `@ServletComponentScan("com.javaming.study.webflux.servlet")` points to a package that doesn't exist (actual: `com.serendipity.servlet`) — harmless no-op, but don't copy the pattern.
- **`boot3-03-logging` uses Log4j2**, not Logback: `spring-boot-starter-logging` is excluded and `spring-boot-starter-log4j2` added. `logback-spring.xml` in resources is dead config; the active file is `log4j2-spring.xml`.
- **`boot3-19-samples` has 8 separate `@SpringBootApplication` main classes** (ioc1–4, aop1–2, event, transaction) and no `spring-boot-maven-plugin`. `spring-boot:run` will not work; run individual mains from the IDE or `mvn exec:java`. The `transaction` package is the only one with real persistence (MyBatis + MyBatis-Plus mappers).
- **Config precedence gotcha:** several modules ship `src/main/resources/config/application.properties`, which **overrides** the root `application.properties`/`.yml` (classpath:/config/ beats classpath:/). Examples: `boot3-01-demo` effective port is 8888 (from `config/`), not 8081 (from `.yml`); `boot3-06-features` effective port is 9000 via the active `dev` profile, not 8000. When debugging "wrong port", check `resources/config/` first.
- **`boot3-02-demo`** is a config-binding / `@ConfigurationProperties` demo (see its `boot3-02-demo 项目详解.md`). Despite the Thymeleaf dependency, there are no templates and the controller is a plain `@RestController` — `CLAUDE.md`'s "Spring MVC + Thymeleaf" description is stale.
- **Package naming is inconsistent** across modules: `com.atguigu.boot` (01, 02), `com.atguigu.logging`/`web` (03, 04), `com.atguigu.boot3.<topic>` (05–14, 16), `com.serendipity` (17, 18), `com.atguigu.<feature>` (19: ioc/aop/event/transaction; 20: ordermq/transactionMq/rocketmq). Don't assume a single convention.

## Repo hygiene

- Git history is all messages "提交" — no conventional commits, no CI, no pre-commit hooks, no linter/formatter config. Match existing style; there is no automated gate to satisfy.
- `.gitignore` excludes `target/`, `.mvn`, `mvnw*`, `*.iml`, `.idea`. None of these are tracked in git.
- Stray untracked artifacts exist (`boot3-09-redis/target_test-classes/`, `.DS_Store`) — don't commit them.
