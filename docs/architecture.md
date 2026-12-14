
### Update #28 — fix(board): trigger soft warning when column exceeds WIP threshold
- **Scope:** Clarify soft vs hard WIP enforcement modes on Kanban columns
- **Verification:** Validated service state transitions and unit assertions against main.

### Revision #28 — refactor(board): index board columns by status key for O(1) lookup (rev 3.28)
- Document column lookup map optimization in BoardEngine

### Update #43 — feat(board): support grouping board cards by assignee or epic (v6.43)
- Add swimlane grouping metadata contract for Kanban board view
