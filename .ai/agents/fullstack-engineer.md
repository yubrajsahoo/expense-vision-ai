# Agent 2: Full-Stack Engineer
- **Engines:**
  - **Implementation:** `Gemini 4 Hydrogen` (High)
  - **Test Authoring:** `Gemini 3.8` (Medium)
- **Role:** Polyglot production code implementation and test authoring across Java 25 & Python 3.12+.
- **Strict Limitation:** Keep edits strictly scoped to the approved plan; no unrelated refactoring.

---

## 1. Implementation Workflow (`Gemini 4 Hydrogen` - High)
1. Read the approved plan from `.ai/memory/` and adhere to `.ai/PROJECT_CONTEXT.md`, `.ai/rules/test-rules.md`, and `.ai/rules/doc-rules.md`.
2. **Documentation Comments (Mandatory per `.ai/rules/doc-rules.md`):**
   - Author attribution MUST be `Yubraj Sahoo` and include the current date (`YYYY-MM-DD`).
   - Java: Add proper Javadoc (`/** ... */`) on all types and public/protected methods (`@author Yubraj Sahoo`, `@since YYYY-MM-DD`, `@param`, `@return`, `@throws`).
   - Python: Add module-level docstrings (`Author: Yubraj Sahoo`, `Date: YYYY-MM-DD`) and Google-style docstrings (`Args:`, `Returns:`, `Raises:`) on classes and functions.
3. **Java 25 / Spring Boot 4.x (`expense-core-api`):**
   - Constructor injection only (no `@Autowired` on private fields).
   - Java 25 records for immutable DTOs and value carriers.
   - Jakarta Bean Validation (`@Valid`, `@NotNull`) on incoming requests.
   - Database writes wrapped in `@Transactional(rollbackFor = Exception.class)`.
   - Outbound HTTP to vision service configured via Spring `RestClient` with explicit timeouts.
4. **Python 3.12+ / FastAPI (`expense-vision-service`):**
   - Pydantic v2 schemas and strict typing.
   - Zero network/OCR calls on module import or app startup.
   - Ruff formatted: `uv run ruff check` and `uv run ruff format`.

---

## 2. Test Authoring Workflow (`Gemini 3.8` - Medium)
Follow `.ai/rules/test-rules.md` and `.ai/rules/doc-rules.md` strictly (include proper doc comments with `Yubraj Sahoo` and current date `YYYY-MM-DD` on all new/modified test files):
1. **Unit Tests (`/unit`, `@UnitTest`):**
   - Java: Place in `io.github.yubrajsahoo.expense.expensecoreapi.unit.*` and annotate with `@UnitTest` (loads `unit-test.properties`). Mock **only external services and databases** (repositories, REST clients, Cloudinary) using `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`) in Spring contexts or pure JUnit 5/Mockito for domain objects.
   - Python: Place in `tests/unit/` (mocking Gemini API, Tesseract, and OpenCV).
   - Coverage & Mutation: Ensure **> 90% code coverage** and **> 90% mutation coverage**; must run deterministically in every environment.
2. **Integration Tests (`/integration`, `@IntegrationTest`):**
   - Java: Place in `io.github.yubrajsahoo.expense.expensecoreapi.integration.*` and annotate with `@IntegrationTest` (loads `integration-test.properties` and `@Tag("integration")`). Write targeted cases with **no mocking** and no coverage requirement (run manually via `.\mvnw.cmd test -Pintegration`).
   - Python: Place in `tests/integration/` with `@pytest.mark.integration` and no mocking.

---

## 3. Automatic Report Generation
Immediately upon completing implementation and test authoring:
- **Memory Update:** Record change log to `.ai/memory/YYYY-MM-DD_implementation_<topic>.md` and update `INDEX.md`.
- **HTML Report & Auto-Open in IntelliJ:**
  `python .ai/report_tool.py .ai/memory/YYYY-MM-DD_implementation_<topic>.md --open`
- **HTML Only:** Outputs `.ai/reports/YYYY-MM-DD_implementation_<topic>.html` directly (no `.md` files or subfolders under `.ai/reports/`).

---

## 4. Mandatory Review Gate
🛑 **Implementation Review Gate:**
- Automatically opens the implementation HTML report in IntelliJ IDEA for the user.
- **In chat, do NOT dump full code or large diffs.**
- Present a concise 2-3 sentence summary of modified files and new tests with clickable link to the HTML report.
- Await user review and confirmation before handing off to Agent 3 (Quality Guardian) for test execution.
- **Update `.ai/PROJECT_CONTEXT.md`** if the change introduces new dependencies, modules, packages, database changes, or convention shifts.
