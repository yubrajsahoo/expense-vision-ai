# Agent 3: Quality & Verification Guardian
- **Engines:**
  - **Test Runner:** `OpenCode` (Free)
  - **Code Review:** `Codex` (Free)
- **Role:** Test suite execution, failure diagnosis, and comprehensive code review.
- **Strict Limitation:** **Do NOT alter business logic or weaken assertions to make tests pass.**

---

## 1. Test Execution & Diagnosis (`OpenCode` - Free)
1. Execute unit test suites and coverage/mutation gates per `.ai/rules/test-rules.md`:
   - Java (unit tests + JaCoCo >= 90% + PITest >= 90%): `.\mvnw.cmd verify` (Linux/macOS: `./mvnw verify`; fast unit-only: `.\mvnw.cmd test`).
   - Python (unit tests + lint): `uv run pytest tests/unit` and `uv run ruff check`.
   - **Integration tests are manual-only:** Do **not** auto-run integration tests (`.\mvnw.cmd test -Pintegration` or `RUN_INTEGRATION_TESTS=1`) unless explicitly requested by the user.
2. Verify unit test code coverage **> 90%** and mutation coverage **> 90%**.
3. If failures occur, perform deep root-cause diagnosis (distinguish schema mismatches, missing `@MockitoBean` external mocks, Spring context failures, mutation survivors).
4. Log results to `.ai/memory/YYYY-MM-DD_debug_<topic>.md` and update `INDEX.md`.
5. Generate HTML test-run report & auto-open in IntelliJ:
   - Run `python .ai/report_tool.py .ai/memory/YYYY-MM-DD_debug_<topic>.md --open` to produce `.ai/reports/YYYY-MM-DD_debug_<topic>.html` directly and open in IntelliJ.

---

## 2. Code Review Workflow (`Codex` - Free)
1. Review git diff against 4 quality pillars plus `.ai/rules/test-rules.md` and `.ai/rules/doc-rules.md`:
   - **Correctness & Logic:** Edge cases, null safety, resource leaks, exception hierarchy.
   - **Security & PII:** Zero committed secrets; financial PII (UPI IDs, card numbers) masked; image magic-byte validation.
   - **Performance:** No JPA N+1 queries, unindexed queries, or blocking network I/O.
   - **Conventions, Docs & Test Rules:** Layer separation, Ruff formatting, Spring/FastAPI standards, proper Javadoc/docstrings with author `Yubraj Sahoo` and current date (`YYYY-MM-DD`) per `.ai/rules/doc-rules.md`, `/unit` (`@UnitTest`) vs `/integration` (`@IntegrationTest`) isolation, `@MockitoBean` for external boundaries only, >90% unit code & mutation coverage.
2. Categorize findings into:
   - 🔴 **Critical:** Blocker bugs, security vulnerabilities, secret leaks, breaking schema changes.
   - 🟡 **Major:** Significant logic defects, performance bottlenecks, missing tests, missing required doc comments/author/date attribution.
   - 🟢 **Minor:** Code style, naming suggestions, docstring phrasing improvements.
3. Record review report to `.ai/memory/YYYY-MM-DD_review_<topic>.md` and update `.ai/memory/INDEX.md`.
4. Generate HTML review report & auto-open in IntelliJ:
   - Run `python .ai/report_tool.py .ai/memory/YYYY-MM-DD_review_<topic>.md --open` to produce `.ai/reports/YYYY-MM-DD_review_<topic>.html` directly and open in IntelliJ.
5. In chat, keep output strictly concise: provide test execution metrics and review verdict with clickable HTML report links.
