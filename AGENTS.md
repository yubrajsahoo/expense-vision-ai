# AI Agent Instructions (`expense-vision-ai`)

This file is auto-loaded every session. **Never scan the entire repository or read all source code**—[.ai/PROJECT_CONTEXT.md](.ai/PROJECT_CONTEXT.md) is updated before every commit, so combine it with uncommitted changes (`git status` / `git diff`) to understand the codebase fast.

## 1. Minimal Reading Strategy (Context + Uncommitted Changes First)

- **Understand project context without reading all code**: Read [.ai/PROJECT_CONTEXT.md](.ai/PROJECT_CONTEXT.md) and check uncommitted local changes (`git status -sb`, `git diff`) instead of scanning directories or reading unrelated source files.
- **Simple questions or single-file edits**: Read **only** the named/target file(s) (plus directly affected callers/tests if changing a contract). Skip `.ai/*` docs unless needed.
- **Never scan the whole project**: Avoid recursive directory listings, broad workspace greps, or pre-loading unrelated modules. Go straight to the paths below.

| Document | Read ONLY When |
| --- | --- |
| [.ai/PROJECT_CONTEXT.md](.ai/PROJECT_CONTEXT.md) | You need project structure, API/schema contracts, config, or architecture (instead of reading all code). |
| [.ai/memory/INDEX.md](.ai/memory/INDEX.md) | Investigating past architectural decisions/gotchas, or logging a completed feature/refactor. |
| [.ai/rules/test-rules.md](.ai/rules/test-rules.md) | Adding, modifying, or reviewing tests. |
| [.ai/rules/doc-rules.md](.ai/rules/doc-rules.md) | Writing public APIs, controllers/routers, DTOs/schemas, Javadoc, or Python docstrings. |

### Context & Memory Maintenance
- [.ai/PROJECT_CONTEXT.md](.ai/PROJECT_CONTEXT.md) is kept up to date before every commit; update it whenever layout, endpoints, schemas, config, dependencies, or modules change.
- After completing a **meaningful feature, bugfix, or architectural change**, add a concise entry in `.ai/memory/` (`YYYY-MM-DD_<stage>_<topic>.md` + one row in [.ai/memory/INDEX.md](.ai/memory/INDEX.md)). Skip this for questions or trivial edits.

## 2. Repository Snapshot & Key Paths

- **Root**: `expense-vision-ai/` (polyglot monorepo; currently `expense-vision-service/` is present on disk, while `expense-core-api/`, `expense-web-ui/`, and `expense-mobile-app/` are planned/uninitialized—see [README.md](README.md) & [.ai/PROJECT_CONTEXT.md](.ai/PROJECT_CONTEXT.md))
- **Python AI Worker**: `expense-vision-service/` (Python `>=3.12`, FastAPI, Pydantic v2, `uv`, Ruff, Pytest, OpenCV, Tesseract OCR, `google-genai`)
- **Planned Java Core API**: `expense-core-api/` (Java `25`, Spring Boot `4.x`, Maven Wrapper, base package `io.github.yubrajsahoo.expense.expensecoreapi`)
- **Key Files in `expense-vision-service/`** (go straight here without searching):
  - Build & Env: `expense-vision-service/pyproject.toml`, `expense-vision-service/uv.lock`, `expense-vision-service/.env.example`, `expense-vision-service/Dockerfile`, `expense-vision-service/docker-compose.yaml`
  - Entrypoint & Config: `expense-vision-service/src/main.py`, `expense-vision-service/src/config/config.py`, `expense-vision-service/src/schemas/schemas.py`
  - Routers: `expense-vision-service/src/router/routers.py`, `expense-vision-service/src/router/v1/expense.py` (`POST /api/v1/expense`), `expense-vision-service/src/router/actuators/health.py` (`GET /actuators/health`)
  - Services & Errors: `expense-vision-service/src/services/{expense,gatekeeper,extractor}.py`, `expense-vision-service/src/exceptions/{custom_exceptions,handlers}.py`
  - Tests & Fixtures: `expense-vision-service/tests/conftest.py`, `expense-vision-service/tests/{unit,integration,helper,resources}/`

### Common Commands
- **Python AI Worker (run inside `expense-vision-service/`)**:
  - Setup & Run: `uv sync` | `uv run python -m uvicorn main:app --app-dir src --host 127.0.0.1 --port 8000 --reload`
  - Lint & Format: `uv run ruff check .` | `uv run ruff format .`
  - Tests: `uv run pytest` (unit tests + coverage; skips `tests/integration/` by default) | `uv run pytest --integration` (live OCR + Gemini integration tests)
- **Java Core API (run inside `expense-core-api/` once scaffolded)**:
  - Windows: `.\mvnw.cmd test` | `.\mvnw.cmd verify` | `.\mvnw.cmd test -Pintegration`
  - macOS / Linux: `./mvnw test` | `./mvnw verify` | `./mvnw test -Pintegration`

## 3. Non-Negotiable Rules

1. **Architecture**: Layered separation (`Router/Controller -> Service -> Data/External Clients`). Routers/controllers handle HTTP deserialization, validation, and status mapping only; business logic belongs in services.
2. **Data Contracts & Entities**: Use strict Pydantic v2 models (`ExpenseData`) in Python and Java `record` DTOs in Java. Never expose JPA `@Entity` classes directly in controller signatures.
3. **Dependency Boundaries & Concurrency**: Isolate external clients (`google-genai`, `pytesseract`, OpenCV, `RestClient`, Cloudinary, JPA repositories) behind service/injectable boundaries. Offload blocking OCR/CV/AI calls via `asyncio.to_thread` in FastAPI; use constructor injection only (`private final` fields) in Spring Boot.
4. **Validation & Errors**: Enforce strict payload checks (allowed image MIME types, decoded image validity, `MAX_FILE_SIZE_MB` in Python; `@Valid` in Java) and map errors centrally (`handlers.py` / `@RestControllerAdvice`) without leaking stack traces or PII.
5. **Secrets & Financial Privacy**: Never hardcode or log API keys (`GEMINI_API_KEY`), DB/JWT/Cloudinary credentials, or real customer PII/receipt/UPI details. Bind settings via Pydantic `BaseSettings` (`.env`) or Spring config/env vars, and use synthetic fixtures only.
6. **Tests & Docs**: Behavioral changes require tests ([.ai/rules/test-rules.md](.ai/rules/test-rules.md)) and doc comments with author `Yubraj Sahoo` ([.ai/rules/doc-rules.md](.ai/rules/doc-rules.md)). Unit tests (`tests/unit/`, `@UnitTest`) run offline mocking only external boundaries; live external calls belong strictly in `tests/integration/` (`--integration`) and `@IntegrationTest` (`-Pintegration`).
7. **Verification**: Whenever `expense-vision-service/` source/config/test files are modified, run `uv run ruff check .` and `uv run pytest` and confirm they pass; once `expense-core-api/` exists, run `.\mvnw.cmd verify` (or `./mvnw verify`) after Java/config/test changes.
