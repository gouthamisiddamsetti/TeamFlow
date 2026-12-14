
### Update #28 — fix(board): trigger soft warning when column exceeds WIP threshold
- **Scope:** Clarify soft vs hard WIP enforcement modes on Kanban columns
- **Verification:** Validated service state transitions and unit assertions against main.

### Revision #28 — refactor(board): index board columns by status key for O(1) lookup (rev 3.28)
- Document column lookup map optimization in BoardEngine

### Update #41 — refactor(core): standardize structured error metadata across domain managers (v6.41)
- Align error code and timestamp fields across all 12 modules
