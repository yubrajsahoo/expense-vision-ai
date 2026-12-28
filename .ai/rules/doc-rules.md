# Documentation Comment Rules & Author Attribution

All agents and developers across `expense-vision-ai` MUST follow these documentation comment standards for every newly created or modified source and test file.

---

## 1. Mandatory Author & Current Date Metadata

Every new or modified file MUST attribute the author and current date (`YYYY-MM-DD`):

- **Author:** `Yubraj Sahoo`
- **Date:** Current date in ISO-8601 `YYYY-MM-DD` format (e.g., `2026-11-30`).
- **When Updating Existing Files:** Keep the original creation `@since` / `Date` if already present (or add it if missing), and ensure `@author Yubraj Sahoo` / `Author: Yubraj Sahoo` is present.

---

## 2. Java (`expense-core-api`) Javadoc Rules

1. **Where Required:**
   - All classes, interfaces, records, enums, and annotations (`public` and package-private).
   - All `public` and `protected` methods, constructors with non-trivial logic/validation, and custom exceptions.
   - All test classes under `/unit` and `/integration` (concise class-level Javadoc with `@author` and `@since`).
2. **Type-Level Javadoc Template:**
   ```java
   /**
    * Concise summary of the class, record, enum, or interface responsibility.
    *
    * @author Yubraj Sahoo
    * @since YYYY-MM-DD
    */
   ```
   - Use standard Javadoc `@since YYYY-MM-DD` for the current date so `javadoc` tooling emits zero unknown-tag warnings.
3. **Method & Constructor Javadoc Template:**
   ```java
   /**
    * Concise description of what the method does and any important invariants.
    *
    * @param inputName description of the parameter
    * @return description of the return value
    * @throws DomainException when a failure condition occurs
    */
   ```
   - Include `@param`, `@return` (for non-`void` methods), and `@throws` tags wherever applicable.
4. **Java Records:**
   - Document record components using `@param componentName ...` on the record's type-level Javadoc alongside `@author Yubraj Sahoo` and `@since YYYY-MM-DD`.

---

## 3. Python (`expense-vision-service`) Docstring Rules

1. **Where Required:**
   - All modules (top-of-file module docstring).
   - All classes (including Pydantic models, services, and custom exceptions).
   - All public functions, FastAPI route handlers, methods, and test classes/functions where behavior is non-obvious.
2. **Module-Level Docstring Template:**
   ```python
   """
   Concise summary of the module's responsibility.

   Author: Yubraj Sahoo
   Date: YYYY-MM-DD
   """
   ```
3. **Class & Function Docstring Style (Google-Style / PEP 257):**
   ```python
   def extract_receipt_data(image_bytes: bytes, content_type: str) -> ExpenseData:
       """Extract structured expense fields from a validated receipt image.

       Args:
           image_bytes: Raw validated image payload bytes.
           content_type: MIME type of the uploaded image.

       Returns:
           Parsed ExpenseData schema populated from OCR and LLM extraction.

       Raises:
           VisionExtractionError: If extraction fails or output is invalid.
       """
   ```
4. **Formatting Compliance:**
   - Keep docstring lines within the Ruff 88-character limit (`uv run ruff check` and `uv run ruff format`).

---

## 4. Security & Privacy in Doc Comments

- **Never** include API keys, passwords, JWT/HMAC secrets, internal endpoints, or real customer PII (names, phone numbers, UPI IDs, receipt details) in doc comments or docstring examples.
- Use synthetic placeholder examples only when illustrating data formats.
