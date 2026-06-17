# Architecture Specification — Ticker Dividend Calculator

This document is the authoritative development rulebook for this project.
All contributors must follow these rules without exception.

---

## 1. Framework & Tools

| Concern | Choice |
|---------|--------|
| Framework | Spring Boot **4.1.0** |
| Language | Java **17** or higher |
| Build tool | Gradle (primary) — Maven acceptable |
| API contract | OpenAPI 3.0 (`api-spec.yaml`) — Spec-Driven Development |

Spring Boot auto-configuration must not be disabled unless there is an explicit,
documented reason. Starter dependencies are preferred over manual bean wiring.

---

## 2. Database — Redis

- The only persistence layer is **Redis**.
- Access Redis exclusively through **Spring Data Redis** using either:
  - `RedisTemplate<String, ?>` for low-level key/value operations, or
  - `@RedisHash` repositories (Spring Data Redis Repositories) for entity-style access.
- Choose one approach per entity type and do not mix them.
- Key naming must follow the pattern `<domain>:<identifier>` in **English**, e.g. `ticker:VOO`.
- TTL policies must be declared explicitly; do not rely on Redis defaults.
- Never embed connection credentials in source code — use `application.properties` / environment variables.

---

## 3. Naming Conventions

All identifiers — classes, methods, variables, constants, Redis keys, and DTO fields —
must be written in **English**. No abbreviations, no transliterations, no mixed languages.

| Artifact | Convention | Example |
|----------|-----------|---------|
| Classes / interfaces | `UpperCamelCase` | `TickerService`, `OrderController` |
| Methods / variables | `lowerCamelCase` | `calculateExpectedDividend`, `stockValueUsd` |
| Constants | `UPPER_SNAKE_CASE` | `MAX_DECIMAL_SCALE` |
| Packages | lowercase, dot-separated | `com.ticker.order` |
| Redis keys | `domain:identifier` | `ticker:VOO` |
| DTO fields | `lowerCamelCase`, English | `dividendYieldPercentage` |
| API paths | `kebab-case` segments | `/api/v1/tickers` |

---

## 4. Financial Precision

> **Rule: never use `double` or `float` for any financial value.**

All fractional share and dividend calculations must use `java.math.BigDecimal`
with `java.math.RoundingMode.HALF_UP`.

### Mandatory calculation pattern

```java
// Scale for intermediate and final financial values
private static final int FINANCIAL_SCALE = 15;
private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

BigDecimal fractionalShares = amountRequestUsd
    .divide(stockValueUsd, FINANCIAL_SCALE, ROUNDING_MODE);

BigDecimal dividendPerShare = stockValueUsd
    .multiply(dividendYieldPercentage)
    .divide(BigDecimal.valueOf(100), FINANCIAL_SCALE, ROUNDING_MODE);

BigDecimal expectedDividend = fractionalShares
    .multiply(dividendPerShare)
    .setScale(FINANCIAL_SCALE, ROUNDING_MODE);
```

### Rules

- Input DTOs that carry financial values must declare them as `BigDecimal`.
- JSON serialization must preserve full precision — do **not** serialize `BigDecimal`
  as a plain `double`. Configure Jackson with `DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS`
  and `JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN`.
- When storing financial values in Redis, serialize as plain decimal strings, never as
  floating-point binary representations.
- Intermediate results must never be cast to `double` or `float` at any stage of the pipeline.

---

## 5. Validations

Use **`jakarta.validation.constraints`** annotations on all request DTOs.
Do not write manual `if`-based validation for constraints that an annotation can express.

### Required annotations

| Scenario | Annotation |
|----------|-----------|
| Field must not be null | `@NotNull` |
| String must not be blank | `@NotBlank` |
| Number must be > 0 | `@Positive` |
| Number must be ≥ 0 | `@PositiveOrZero` |
| Integer range | `@Min` / `@Max` |
| String pattern | `@Pattern(regexp = "...")` |
| Date string format | `@Pattern` matching `\d{4}-\d{2}-\d{2}` or a custom validator |
| Collection not empty | `@NotEmpty` |

### Controller layer

Every controller method that accepts a request body or query parameter must be
annotated with `@Valid` (body) or `@Validated` (class-level for query params).
Validation failures must return `400 Bad Request` with a structured error body
consistent with the `ErrorResponse` schema defined in `api-spec.yaml`.

### Example DTO

```java
public record TickerInputDto(
    @NotBlank
    String ticker,

    @NotNull @Positive
    BigDecimal stockValueUsd,

    @NotNull @PositiveOrZero
    BigDecimal dividendYieldPercentage,

    @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}")
    String dividendPaymentDate
) {}
```

---

## 6. Package Structure

```
com.ticker
├── controller      # REST controllers — no business logic
├── service         # Business logic and calculations
├── repository      # Redis access (RedisTemplate or @RedisHash)
├── dto             # Request / response records or classes
├── model           # Domain entities stored in Redis
├── config          # Spring configuration beans
└── exception       # Custom exceptions and global @ControllerAdvice
```

Controllers must not call repositories directly. All access flows through the service layer.

---

## 7. General Rules

- **Spec-first**: every endpoint must exist in `api-spec.yaml` before its implementation begins.
- **No magic numbers**: extract numeric constants (scales, multipliers) into named `static final` fields.
- **No `System.out.println`**: use SLF4J (`LoggerFactory.getLogger(...)`) for all logging.
- **No checked exceptions leaking into controllers**: wrap them in custom runtime exceptions handled by `@ControllerAdvice`.
- **Test coverage**: every service method that performs a financial calculation must have a dedicated unit test asserting `BigDecimal` equality at the expected scale.
