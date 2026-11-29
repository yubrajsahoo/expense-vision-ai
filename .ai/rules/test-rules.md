# Testing Rules & Quality Gates

All agents and developers across `expense-vision-ai` MUST strictly follow this two-tier testing specification (`unit` vs `integration`).

---

## 1. Test Classification Matrix

| Dimension | Unit Tests | Integration Tests |
| :--- | :--- | :--- |
| **Java Package** | `io.github.yubrajsahoo.expense.expensecoreapi.unit.*` | `io.github.yubrajsahoo.expense.expensecoreapi.integration.*` |
| **Python Directory** | `expense-vision-service/tests/unit/` | `expense-vision-service/tests/integration/` |
| **Annotation / Marker** | Java: `@UnitTest` (`@Tag("unit")`, `@ActiveProfiles("unit-test")`, `unit-test.properties`)<br>Python: None (default execution) | Java: `@IntegrationTest` (`@Tag("integration")`, `@ActiveProfiles("integration-test")`, `integration-test.properties`)<br>Python: `@pytest.mark.integration` |
| **Properties File** | `expense-core-api/src/test/resources/unit-test.properties` | `expense-core-api/src/test/resources/integration-test.properties` |
| **Mocking Policy** | **Mock ONLY external services & databases** (repositories, REST clients, Cloudinary, Gemini, Tesseract). Never mock internal domain/business logic under test. | **No mocking.** Exercise real DB, real Spring context wiring, or real external dependencies. |
| **Java Spring Mock Annotation** | Use `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`) to mock external services/DBs in Spring slice/unit tests. | Do not use `@MockitoBean` or `@Mock`. |
| **Code Coverage** | **> 90%** line & branch coverage (`jacoco-maven-plugin`) | **Not required** (excluded from coverage gates). |
| **Mutation Coverage** | **> 90%** mutation score (`pitest-maven`) | **Not required** (excluded from mutation gates). |
| **Execution Cadence** | **Runs automatically on every build & in every environment.** | **Manual execution only.** Excluded from default builds. |

---

## 2. Unit Test Rules (`/unit`, `@UnitTest`)

1. **Package & Annotation:**
   - Java: Every unit test class MUST live under `src/test/java/io/github/yubrajsahoo/expense/expensecoreapi/unit/...` and be annotated with `@UnitTest` (`io.github.yubrajsahoo.expense.expensecoreapi.annotation.UnitTest`), which applies `@Tag("unit")`, `@ActiveProfiles("unit-test")`, and `classpath:unit-test.properties`.
   - Python: Every unit test MUST live under `tests/unit/`.
2. **External-Only Mocking & `@MockitoBean`:**
   - Only external boundaries (databases/JPA repositories, external HTTP services via `RestClient`, Cloudinary, Gemini SDK, `pytesseract`) may be mocked.
   - In Spring test contexts/slices, use `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`) rather than deprecated `@MockBean`.
   - For pure POJO/entity/domain logic tests where no Spring context is needed, use JUnit 5 (and Mockito only if mocking an external boundary).
3. **Coverage & Mutation Gates (> 90%):**
   - Unit tests MUST achieve **> 90% code coverage** (line & branch) and **> 90% mutation coverage** on target production classes.
   - Environment-specific server configs (`config.*`) are excluded from unit coverage gates.
4. **Environment Portability & Build Execution:**
   - Must execute offline with zero external network calls, zero running DB servers, and zero OCR binaries.
   - Commands:
     - Java (unit tests): `.\mvnw.cmd test` (Linux/macOS: `./mvnw test`)
     - Java (unit tests + JaCoCo >= 90% + PITest >= 90%): `.\mvnw.cmd verify` (Linux/macOS: `./mvnw verify`)
     - Python (unit tests): `uv run pytest tests/unit`

---

## 3. Integration Test Rules (`/integration`, `@IntegrationTest`)

1. **Package & Annotation:**
   - Java: Every integration test class MUST live under `src/test/java/io/github/yubrajsahoo/expense/expensecoreapi/integration/...` and be annotated with `@IntegrationTest` (`io.github.yubrajsahoo.expense.expensecoreapi.annotation.IntegrationTest`), which applies `@Tag("integration")`, `@ActiveProfiles("integration-test")`, and `classpath:integration-test.properties`.
   - Python: Every integration test MUST live under `tests/integration/` and be decorated with `@pytest.mark.integration`.
2. **Targeted Scope (No Coverage Gate):**
   - Write targeted test cases verifying real persistence queries, constraints, Spring wiring, or real external APIs.
   - Integration tests are **excluded** from JaCoCo and PITest coverage gates.
3. **Zero Mocking:**
   - Do **not** mock repositories, databases, or services in integration tests.
4. **Manual Execution Only:**
   - `expense-core-api/pom.xml` excludes both `@Tag("integration")` and `**/integration/**` from `maven-surefire-plugin` by default so integration tests do **not** run automatically on builds.
   - Developers run integration tests manually when needed:
     - Java: `.\mvnw.cmd test -Pintegration` (Linux/macOS: `./mvnw test -Pintegration`)
     - Python: `$env:RUN_INTEGRATION_TESTS="1"; uv run pytest -m integration tests/integration`
