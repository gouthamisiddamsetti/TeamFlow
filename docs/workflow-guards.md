
### Update #9 — fix(workflow): block recursive trigger loops in automation rules
- **Scope:** Add max depth check (depth <= 3) for chained automation triggers
- **Verification:** Validated service state transitions and unit assertions against main.
