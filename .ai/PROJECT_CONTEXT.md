# Project Context & Architecture Reference

> **Purpose:** Single architectural and technical reference for `expense-vision-ai`, updated before every commit. Read this together with any uncommitted changes (`git status` / `git diff`) so agents can understand the codebase, wire contracts, and design features without scanning the repository or reading all source files.
> **Companion Docs:** [AGENTS.md](../AGENTS.md) (always-loaded session rules & commands) | [.ai/rules/test-rules.md](rules/test-rules.md) | [.ai/rules/doc-rules.md](rules/doc-rules.md)

---

## 1. Monorepo Status & Modules

| Module | Status | Stack | Role |
| :--- | :--- | :--- | :--- |
| `expense-vision-service/` | **Implemented** | Python `>=3.12`, FastAPI, Uvicorn, Pydantic v2, `uv`, OpenCV, Tesseract OCR, `google-genai`, Ruff, Pytest | AI worker & Gatekeeper microservice validating receipt/UPI images and extracting structured JSON |
| `expense-core-api/` | **Implemented (Vision Extraction & Persistence)** | Java `25`, Spring Boot `4.2.0`, Maven Wrapper, WebMVC, Data JPA, Flyway, Validation, Actuator, SpringDoc (`3.2.1`), MapStruct (`1.6.3`), H2 / PostgreSQL, Lombok, Surefire, JaCoCo (`0.8.16`), PITest (`1.30.2`), Sonar (`5.9.0.7382`) | Core Spring Boot service orchestrating receipt upload validation, `expense-vision-service` extraction, and persistence |
| `expense-web-ui/` | **Planned (Version 1)** | React, Vite, TypeScript | Web dashboard for drag-and-drop receipt upload and editable expense ledger |
| `expense-mobile-app/` | **Planned (Version 2)** | React Native (Android) | Mobile app with OS Share Target Intent to capture UPI screenshots directly |

---

## 2. Actual Repository Layout

```text
expense-vision-ai/
├── AGENTS.md                           # Auto-loaded agent rules, key paths, and common commands
├── README.md                           # High-level platform overview and product roadmap
├── .gitignore                          # Ignores .ai/memory/, .ai/reports/, reports/, data/, /.idea/
├── .ai/
│   ├── PROJECT_CONTEXT.md              # This architectural & technical reference
│   ├── rules/
│   │   ├── doc-rules.md                # Javadoc & Python docstring standards (author: Yubraj Sahoo)
│   │   └── test-rules.md               # Unit vs Integration testing tiers & quality gates
│   ├── memory/                         # Local execution logs (git-ignored; indexed in INDEX.md)
│   └── reports/                        # Local HTML reports (git-ignored)
│
├── expense-vision-service/             # IMPLEMENTED Python 3.12+ FastAPI AI worker
│   ├── pyproject.toml                  # Dependencies, Ruff (py312, len 88), Pytest + coverage (>=80%)
│   ├── uv.lock                         # Deterministic uv lockfile
│   ├── .env.example                    # Environment variable template (local .env is git-ignored)
│   ├── Dockerfile                      # python:3.12-slim-bookworm + tesseract-ocr + OpenCV libs + uv
│   ├── .dockerignore
│   ├── docker-compose.yaml             # Local compose setup (git-ignored via /docker-compose.yaml)
│   ├── README.md
│   ├── src/
│   │   ├── main.py                     # create_app() factory, module-level app, Uvicorn entrypoint
│   │   ├── config/config.py            # Pydantic BaseSettings (settings singleton) & configure_logging()
│   │   ├── exceptions/
│   │   │   ├── custom_exceptions.py    # AppException (500), InvalidImageError (400), ExtractionError (502)
│   │   │   └── handlers.py             # Global FastAPI exception handlers -> standardized JSON errors
│   │   ├── router/
│   │   │   ├── routers.py              # Aggregates actuators_router (/actuators) & api_v1_router (/api/v1)
│   │   │   ├── actuators/health.py     # GET /actuators/health
│   │   │   └── v1/expense.py           # POST /api/v1/expense
│   │   ├── schemas/schemas.py          # ExpenseData Pydantic contract
│   │   └── services/
│   │       ├── expense.py              # Payload validation + asyncio.to_thread orchestration
│   │       ├── gatekeeper.py           # OpenCV grayscale + Tesseract OCR financial keyword filter
│   │       └── extractor.py            # Google GenAI SDK structured JSON extraction
│   └── tests/
│       ├── conftest.py                 # app/client fixtures & --integration opt-in skipping logic
│       ├── helper/
│       │   ├── mock_helper.py          # MockHelper / mock_method / mock_generate_content utilities
│       │   └── resource_utils.py       # Synthetic fixture loaders (bytes / JSON)
│       ├── resources/
│       │   ├── images/                 # valid_financial_image.png, invalid_financial_image.png
│       │   └── json/                   # valid_expense_response.json, non_financial_expense_response.json
│       ├── unit/                       # Offline unit tests mirroring src/ modules
│       └── integration/                # Live OCR + Gemini tests (router/ and services/)
│
├── expense-core-api/                   # INITIALIZED Java 25 + Spring Boot 4.2.0 scaffold
│   ├── pom.xml                         # Boot 4.2.0, Surefire, JaCoCo 0.8.16, PITest 1.30.2, Sonar 5.9.0.7382
│   ├── .env.example                    # Local/prod environment variable template
│   ├── .gitignore                      # Ignores /data/ and .env alongside Maven/IDE artifacts
│   ├── lombok.config                   # Marks Lombok-generated code with @lombok.Generated
│   ├── mvnw / mvnw.cmd                 # Maven Wrapper
│   ├── src/main/
│   │   ├── java/io/github/yubrajsahoo/vision/expensecoreapi/
│   │   │   ├── ExpenseCoreApiApplication.java
│   │   │   ├── config/{VisionServiceProperties,VisionClientConfig,H2TcpServerConfig}.java
│   │   │   ├── constants/VisionConstants.java
│   │   │   ├── controller/ExpenseVisionController.java
│   │   │   ├── dto/{ExpenseExtractionResponse,VisionExpenseResponse,VisionErrorResponse}.java
│   │   │   ├── entity/Expense.java
│   │   │   ├── exception/
│   │   │   │   ├── VisionServiceException.java
│   │   │   │   └── handler/GlobalExceptionHandler.java
│   │   │   ├── mapper/ExpenseMapper.java
│   │   │   ├── repository/ExpenseRepository.java
│   │   │   ├── client/
│   │   │   │   ├── VisionClientService.java
│   │   │   │   └── impl/VisionClientServiceImpl.java
│   │   │   └── service/
│   │   │       ├── ExpenseVisionService.java
│   │   │       └── impl/ExpenseVisionServiceImpl.java
│   │   └── resources/
│   │       ├── db/migration/V1__create_expenses_table.sql
│   │       ├── application.yaml        # Port, default profile (dev), .env import, open-in-view=false, 10MB upload, vision.service.*
│   │       ├── application-dev.yml     # H2 file DB (MODE=PostgreSQL), H2 console, show-sql, Flyway, ddl-auto=validate
│   │       └── application-prod.yml    # Neon PostgreSQL (${DB_URL}), Flyway, ddl-auto=validate, H2/Swagger off
│   └── src/test/
│   │   ├── java/io/github/yubrajsahoo/vision/expensecoreapi/
│   │   │   ├── annotation/{UnitTest,IntegrationTest}.java
│   │   │   ├── helper/DataBuilder.java
│       │   ├── unit/
│       │   │   ├── ExpenseCoreApiApplicationTest.java
│       │   │   ├── client/impl/VisionClientServiceImplTest.java
│       │   │   ├── controller/ExpenseVisionControllerTest.java
│       │   │   ├── entity/ExpenseTest.java
│       │   │   ├── mapper/ExpenseMapperTest.java
│       │   │   └── service/impl/ExpenseVisionServiceImplTest.java
│       │   └── integration/
│       │       ├── ExpenseCoreApiApplicationIntegrationTest.java
│       │       ├── client/impl/VisionClientServiceImplIntegrationTest.java
│       │       ├── controller/ExpenseVisionControllerIntegrationTest.java
│       │       ├── repository/ExpenseRepositoryIntegrationTest.java
│       │       └── service/impl/ExpenseVisionServiceImplIntegrationTest.java
│       └── resources/{unit-test,integration-test}.properties
├── expense-web-ui/                     # PLANNED (not yet on disk) - React + Vite + TypeScript
└── expense-mobile-app/                 # PLANNED (not yet on disk) - React Native Android
```

---

## 3. End-to-End Architecture & Request Flow

### A. Current Standalone Pipeline (`expense-vision-service`)

```text
Client
  │  POST /api/v1/expense (multipart/form-data: image)
  ▼
router/v1/expense.py
  │  await services.expense.extract_expense_data(image)
  ▼
services/expense.py
  ├─ 1. Check file.content_type ∈ {image/png, image/jpeg, image/jpg, image/webp} ──► 400 InvalidImageError
  ├─ 2. Read bytes; reject empty or > settings.max_file_size_bytes (10 MB)     ──► 400 InvalidImageError
  ├─ 3. Offload via asyncio.to_thread -> gatekeeper.is_valid_financial_image()
  │     ├─ Decode with cv2.imdecode -> BGR2GRAY -> pytesseract (--psm 11)
  │     └─ No financial keyword match (or decode/OCR failure) ──► 200 OK ExpenseData(is_financial=False)
  └─ 4. Offload via asyncio.to_thread -> extractor.extract_expense_data()
        ├─ Gemini generate_content(response_mime_type="application/json", response_schema=ExpenseData)
        ├─ Validate with ExpenseData.model_validate_json(...)
        └─ Empty response / upstream exception ──► 502 ExtractionError
```

### B. Target Platform Flow (Once `expense-core-api` & Clients Exist)

```text
expense-web-ui / expense-mobile-app
  │  HTTPS + JWT Bearer Token (multipart image upload)
  ▼
expense-core-api (Spring Boot Gateway)
  ├─ 1. Spring Security OAuth2 Resource Server validates JWT & user identity
  ├─ 2. Upload/store receipt image in Cloudinary (sanitized filenames)
  ├─ 3. Call expense-vision-service POST /api/v1/expense via RestClient (with timeouts)
  ├─ 4. Map ExpenseData -> JPA Entity (MapStruct) & persist in Neon PostgreSQL (H2 in dev)
  └─ 5. Return Java record DTO (or RFC 7807 / ProblemDetail error) to client
```

---

## 4. `expense-vision-service` Technical Reference (Implemented)

### A. API Endpoints & Contracts

1. **Health Check — `GET /actuators/health`**
   - Response `200 OK`:
     ```json
     { "name": "expense-vision-service", "status": "healthy" }
     ```
   - OpenAPI docs served by FastAPI at `/docs`, `/redoc`, and `/openapi.json`.

2. **Extract Expense — `POST /api/v1/expense`**
   - Request: `multipart/form-data` with required field `image: UploadFile`.
   - Allowed MIME types (`_ALLOWED_CONTENT_TYPES`): `image/png`, `image/jpeg`, `image/jpg`, `image/webp`.
   - Response `200 OK` (`ExpenseData` in `src/schemas/schemas.py`):
     | Field | Type | Default | Notes |
     | :--- | :--- | :--- | :--- |
     | `is_financial` | `bool` | *required* | `false` when Gatekeeper rejects image (all other fields `null`, Gemini skipped) |
     | `merchant_name` | `str \| None` | `None` | Merchant or recipient name |
     | `amount` | `float \| None` | `None` | Total transaction or receipt amount |
     | `date` | `str \| None` | `None` | ISO date string (`YYYY-MM-DD`) |
     | `payment_method` | `str \| None` | `None` | e.g., `UPI`, `Card`, `Cash` |
     | `utr_number` | `str \| None` | `None` | UPI Unique Transaction Reference, if present |

3. **Error Envelope (`src/exceptions/handlers.py` & `custom_exceptions.py`)**
   - Standardized JSON body for `AppException` and unhandled errors:
     ```json
     { "error": "<ErrorName>", "message": "<message>", "path": "<request.url.path>" }
     ```
   - Status mappings:
     - `400 Bad Request` (`InvalidImageError`): unsupported `content_type`, empty file, or size exceeding `max_file_size_bytes`.
     - `422 Unprocessable Entity`: FastAPI request validation failure (e.g., missing `image` field).
     - `502 Bad Gateway` (`ExtractionError`): Gemini returns empty text or raises an upstream/validation error inside `services.expense.extract_expense_data`.
     - `500 Internal Server Error` (`InternalServerError`): uncaught `Exception` -> `"An unexpected error occurred."` (no stack trace exposed).

### B. Configuration & Environment (`src/config/config.py` & `.env.example`)

`Settings(BaseSettings)` reads from environment variables and `.env` (`utf-8`):

| Env Var | Field | Type | Default (`Settings`) | Notes |
| :--- | :--- | :--- | :--- | :--- |
| `GEMINI_API_KEY` | `gemini_api_key` | `str` | *Required* | No default; missing value fails `Settings()` instantiation |
| `GEMINI_MODEL` | `gemini_model` | `str` | `"gemini-3.8-flash"` | Passed to `genai.Client.models.generate_content` |
| `HOST` | `host` | `str` | `"0.0.0.0"` | `.env.example` overrides to `127.0.0.1` for local dev |
| `PORT` | `port` | `int` | `8000` | Server port |
| `RELOAD` | `reload` | `bool` | `True` | `Dockerfile` & `docker-compose.yaml` override to `false` |
| `MAX_FILE_SIZE_MB` | `max_file_size_mb` | `int` | `10` | `settings.max_file_size_bytes` = `max_file_size_mb * 1024 * 1024` |

### C. Dependencies, Tooling & Implementation Gotchas

- **Runtime Dependencies (`pyproject.toml`):** `fastapi>=0.163.1`, `uvicorn>=0.54.0`, `pydantic>=2.14.3`, `pydantic-settings>=2.16.3`, `google-genai>=3.3.0`, `opencv-python>=5.0.0.93`, `pytesseract>=0.3.13`, `python-multipart>=0.0.34`.
- **Dev Dependencies:** `pytest>=9.2.0`, `pytest-cov>=7.1.0`, `ruff>=0.17.5`.
- **Import Path Convention:** `pyproject.toml` sets `pythonpath = ["src"]`, so application modules import without the `src.` prefix (e.g., `from config.config import settings`, `from schemas.schemas import ExpenseData`, `import services.expense`). Run app with `--app-dir src` (`uv run python -m uvicorn main:app --app-dir src ...`).
- **Module-Import Instantiation:** `config.config` creates `settings = Settings()` at import time, and `services.extractor` creates `_client = genai.Client(api_key=settings.gemini_api_key)` at import time. Tests/commands importing these modules require `GEMINI_API_KEY` in `.env` or environment (unless `Settings(_env_file=None)` is constructed explicitly in isolated config tests).
- **Gatekeeper Details (`services/gatekeeper.py`):** Uses `cv2.imdecode` -> grayscale -> `pytesseract.image_to_string(..., config="--psm 11")` -> lowercase regex `r"₹|\b(?:rs|inr|upi|total|amount|paid|sent|transaction)\b"`. Catches exceptions internally and returns `False` on invalid/undecodable payloads or missing Tesseract binary.
- **Validation & Persistence Bounds:** `ExpenseData` enforces `max_length` (`255`/`50`/`100` for `merchant_name`, `payment_method`, `utr_number`) and `0 <= amount <= 9999999999.99` matching `expenses` (`NUMERIC(12, 2)`). `expense-vision-service` checks HTTP `file.content_type` + size + `cv2.imdecode`; magic-byte verification and filename sanitization are enforced at the `expense-core-api` boundary.
- **Docker Runtime (`Dockerfile`):** `python:3.12-slim-bookworm` installing `tesseract-ocr`, `tesseract-ocr-eng`, `libgl1`, `libglib2.0-0`, `libgomp1`; runs `uv sync --frozen --no-dev --no-install-project` as non-root user `app`, healthchecks `/actuators/health`.
- **Testing & Coverage (`pyproject.toml` & `tests/conftest.py`):**
  - Default `pytest` `addopts`: `-v --cov=src --cov-branch --cov-report=term-missing --cov-report=html --cov-fail-under=80`.
  - `tests/conftest.py` skips `tests/integration/` and `@pytest.mark.integration` by default; pass `--integration` (`uv run pytest --integration`) to run live OCR + Gemini tests.
  - Project target coverage in `.ai/rules/test-rules.md` is `> 90%` (while `pyproject.toml` enforces `>= 80%` fail-under).

---

## 5. `expense-core-api` Status & Target Design

### A. Current `expense-core-api` Setup (Java 25 + Spring Boot 4.2.0)

- **Base Package & Build:** `io.github.yubrajsahoo.vision.expensecoreapi`, Maven Wrapper (`mvnw` / `mvnw.cmd`), `pom.xml` (Spring Boot `4.2.0`, Java `25`, `springdoc-openapi-starter-webmvc-ui` `3.2.1`, Flyway + `flyway-database-postgresql`, H2 + PostgreSQL, Lombok + `lombok.config`).
- **Configured Quality & Analysis Plugins (`pom.xml`):**
  - `maven-surefire-plugin`: excludes `@Tag("integration")` and `**/integration/**` by default; `integration` Maven profile (`-Pintegration`) runs only `@Tag("integration")` and skips JaCoCo/PITest.
  - `jacoco-maven-plugin` (`0.8.16`): generates XML/HTML reports (`target/site/jacoco/jacoco.xml`) and enforces `>= 90%` line and branch coverage in `verify` (excluding `**/config/**`, `**/dto/**`, `**/annotation/**`).
  - `pitest-maven` (`1.30.2`) + `pitest-junit5-plugin` (`1.2.3`): enforces `>= 90%` mutation and coverage thresholds in `verify` against `io.github.yubrajsahoo.vision.expensecoreapi.*` via `*.unit.*` tests.
  - `sonar-maven-plugin` (`5.9.0.7382`): wired to `target/site/jacoco/jacoco.xml` via `sonar.coverage.jacoco.xmlReportPaths` and `sonar.coverage.exclusions`.
- **Data & Config (`application*.yml`):** Default profile `dev` (`application.yaml` imports `optional:file:.env[.properties]` and sets `spring.jpa.open-in-view=false`). `dev` starts an H2 TCP server (`H2TcpServerConfig`, loading `org.h2.tools.Server` reflectively so `com.h2database:h2` stays in `runtime` scope, bound via `h2.bindAddress=${h2.tcp.bind-address:127.0.0.1}`, port `${H2_TCP_PORT:9092}`, scoped to `${H2_TCP_BASE_DIR:data}`, `-ifNotExists`) before `dataSource`, connects via `${H2_URL:jdbc:h2:tcp://${H2_TCP_BIND_ADDRESS:127.0.0.1}:${H2_TCP_PORT:9092}/expensedb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE}`, enables `/h2-console`, `flyway.enabled=true`, and `ddl-auto=validate`; `prod` uses Neon PostgreSQL (`${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}`), `flyway.enabled=true`, `ddl-auto=validate`, and disables H2 console / SpringDoc endpoints.
- **Vision REST Client, Controller & Persistence (Implemented):**
  - `VisionServiceProperties` (`vision.service.{base-url,connect-timeout,read-timeout}`, defaults `http://localhost:8000`, `5s`, `30s`; validated positive timeouts via `@AssertTrue`) + `VisionClientConfig` (`RestClient` backed by `JdkClientHttpRequestFactory`).
  - `VisionClientService` interface in `client/` (`processExpenseImage(MultipartFile)`) implemented by `VisionClientServiceImpl` (`client/impl/`): parses/normalizes MIME parameters, sanitizes or defaults blank multipart filenames, calls `POST /api/v1/expense`, preserves safe `400 Bad Request` messages, and maps non-400/empty-body/transport failures to `502 Bad Gateway` without leaking upstream error text.
  - `ExpenseVisionController` (`POST /api/v1/expenses/extract`) returns `ExpenseExtractionResponse` (`id`, `is_financial`, `merchant_name`, `amount`, `date`, `payment_method`, `utr_number`, `created_at`, `updated_at`), with `exception/handler/GlobalExceptionHandler` extending `ResponseEntityExceptionHandler` (plus `MultipartException` -> `400` and `MaxUploadSizeExceededException` -> `413` formatted from `spring.servlet.multipart.max-file-size`).
  - `ExpenseVisionService` interface in `service/` (`processExpenseImage(MultipartFile)`) implemented by `ExpenseVisionServiceImpl` (`service/impl/`): validates empty payload, parsed MIME allowlist, configured max file size (`413`), and PNG/JPEG/WebP magic bytes (using signature constants in `VisionConstants`); forwards the upload to `VisionClientService`; validates extracted string lengths and non-negative `NUMERIC(12, 2)` amount bounds (`502` on violation); maps/persists financial responses via MapStruct `ExpenseMapper` (`toEntity` logging a warning on invalid date format without PII, and `toExtractionResponse` combining vision fields with optional persisted `Expense` metadata) and `ExpenseRepository`.
  - Persistence: `entity/Expense.java` (`expenses` table, `UUID` PK, `NUMERIC(12,2)` `amount`, `DATE` `transaction_date`, indexes on `transaction_date` and `utr_number`, `@PrePersist`/`@PreUpdate` timestamps), `repository/ExpenseRepository.java`, and Flyway migration `db/migration/V1__create_expenses_table.sql` (including `chk_expenses_amount_non_negative CHECK (amount IS NULL OR amount >= 0)`).
  - Shared constants & helpers in `constants/VisionConstants.java` (`EXTRACT_EXPENSE_PATH`, `IMAGE_PART_NAME`, `MAX_FILE_SIZE_BYTES`, `MAX_MERCHANT_NAME_LENGTH`, `MAX_PAYMENT_METHOD_LENGTH`, `MAX_UTR_NUMBER_LENGTH`, `MAX_AMOUNT`, `PNG_SIGNATURE`, `JPEG_SIGNATURE`, `WEBP_RIFF_SIGNATURE`, `WEBP_FORMAT_SIGNATURE`, `MAX_HEADER_BYTES`, `ALLOWED_CONTENT_TYPES`, `parseBaseContentType`, `maxFileSizeExceededMessage`).
  - DTO records: `ExpenseExtractionResponse`, `VisionExpenseResponse` (`is_financial`, `merchant_name`, `amount` as `BigDecimal`, `date`, `payment_method`, `utr_number`), `VisionErrorResponse`.
  - Unit tests: `ExpenseCoreApiApplicationTest`, `ExpenseTest`, `ExpenseMapperTest`, `VisionClientServiceImplTest` (`MockRestServiceServer`), `ExpenseVisionServiceImplTest`, and `ExpenseVisionControllerTest`.
  - Integration tests (Flyway enabled with `ddl-auto=validate` in `integration-test.properties`; paths resolved via `DataBuilder` from classpath module root): `ExpenseCoreApiApplicationIntegrationTest`, `ExpenseRepositoryIntegrationTest`, `VisionClientServiceImplIntegrationTest`, `ExpenseVisionServiceImplIntegrationTest`, and `ExpenseVisionControllerIntegrationTest`.
- **Pending Security & Storage Features:** Spring Security OAuth2 Resource Server (JWT verification) and Cloudinary receipt storage integration.
  - Define explicit `@Column` names, constraints, and indexes.
  - Prefer lazy fetching on associations; use join fetches or entity graphs to avoid N+1 queries.
  - Wrap write service methods in `@Transactional(rollbackFor = Exception.class)`.
- **Security & Integrations:**
  - Spring Security + OAuth2 Resource Server (JWT verification).
  - Cloudinary SDK for temporary/receipt image storage (sanitize filenames; never trust raw `OriginalFilename`).
  - Configured Spring `RestClient` bean with explicit connect/read timeouts calling `expense-vision-service` (`POST /api/v1/expense`), translating HTTP 4xx/5xx into domain exceptions.
  - MapStruct for clean `@Entity` <-> Java `record` DTO conversion; never expose JPA entities in controllers.
- **Spring Conventions:**
  - Constructor injection only (`private final` fields; never field `@Autowired`).
  - Jakarta Bean Validation (`@Valid`, `@NotNull`, `@NotBlank`, `@Positive`, etc.) on controller request DTOs.
  - Centralized `@RestControllerAdvice` error handling without leaking stack traces, SQL, or customer PII.
- **Planned Testing Layout (per `.ai/rules/test-rules.md`):**
  - `@UnitTest` (`unit.*` package, `unit-test.properties`, `@MockitoBean` for external DB/HTTP boundaries only): runs via `.\mvnw.cmd test`; verified with `> 90%` JaCoCo + PITest gates via `.\mvnw.cmd verify`.
  - `@IntegrationTest` (`integration.*` package, `integration-test.properties`, `@Tag("integration")`, zero mocking): excluded from default builds; run manually via `.\mvnw.cmd test -Pintegration`.

### B. Planned Frontends

- **`expense-web-ui` (Version 1):** React + Vite + TypeScript; drag-and-drop receipt/screenshot upload and editable expense data table backed by `expense-core-api`.
- **`expense-mobile-app` (Version 2):** React Native Android app implementing native OS Share Target Intent so UPI payment screenshots can be shared directly to `expense-core-api`.

---

## 6. Cross-Cutting Standards & Commands Summary

- **Layering:** `Router/Controller` (HTTP, validation, status mapping) -> `Service` (orchestration, transactions, business rules) -> `Data/External Clients` (JPA, `RestClient`, Gemini, Tesseract, OpenCV, Cloudinary).
- **Secrets & Financial Privacy:** Never commit or log API keys (`GEMINI_API_KEY`), DB/JWT/Cloudinary credentials, extracted receipt contents, UTR numbers, or real customer PII. Use synthetic fixtures only.
- **Upload Security:** Enforce MIME allowlists, magic-byte inspection (target for any storage/gateway layer), explicit size bounds (`10 MB` default), and sanitized storage filenames.
- **Attribution & Docstrings:** All new/modified source and test files must follow [.ai/rules/doc-rules.md](rules/doc-rules.md) (`Author: Yubraj Sahoo` / `@author Yubraj Sahoo`, ISO `YYYY-MM-DD`).
- **Verification Commands:**
  - Python (`expense-vision-service/`):
    - Lint & format: `uv run ruff check .` | `uv run ruff format .`
    - Unit tests (offline): `uv run pytest` (or `uv run pytest tests/unit`)
    - Integration tests (live OCR + Gemini): `uv run pytest --integration`
  - Java (`expense-core-api/`, once scaffolded):
    - Unit tests & coverage/mutation gates: `.\mvnw.cmd verify` (macOS/Linux: `./mvnw verify`)
    - Integration tests: `.\mvnw.cmd test -Pintegration` (macOS/Linux: `./mvnw test -Pintegration`)
