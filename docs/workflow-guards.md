
### Update #22 — fix(workflow): ignore archived items when evaluating stale-card rules
- **Scope:** Skip ARCHIVED status in daily stale task sweep
- **Verification:** Validated service state transitions and unit assertions against main.

### Update #37 — fix(workflow): block recursive trigger loops in automation rules (v6.37)
- Add max depth check for chained automation triggers
