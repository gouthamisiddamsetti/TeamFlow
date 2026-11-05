package TeamFlow;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectMemberController {

    private final JdbcTemplate jdbc;

    public ProjectMemberController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Get members of a project accessible to the logged-in user
    @GetMapping("/{projectId}/members")
    public ResponseEntity<?> getProjectMembers(
            @PathVariable int projectId,
            HttpSession session) {

        int userId =
                ((Number) session.getAttribute("userId")).intValue();

        Integer allowed = jdbc.queryForObject(
            "SELECT COUNT(*) FROM project_members " +
            "WHERE project_id = ? AND user_id = ?",
            Integer.class,
            projectId,
            userId
        );

        if (allowed == null || allowed == 0) {
            return ResponseEntity.status(403)
                    .body("You are not a member of this project");
        }

        List<Map<String, Object>> members = jdbc.queryForList(
            "SELECT u.id, u.name, u.email, pm.role " +
            "FROM project_members pm " +
            "JOIN users u ON pm.user_id = u.id " +
            "WHERE pm.project_id = ? " +
            "ORDER BY u.name",
            projectId
        );

        return ResponseEntity.ok(members);
    }

    // Add a registered user to a project
    @PostMapping("/{projectId}/members")
    public ResponseEntity<?> addProjectMember(
            @PathVariable int projectId,
            @RequestBody Map<String, Object> body,
            HttpSession session) {

        int userId =
                ((Number) session.getAttribute("userId")).intValue();

        Integer owner = jdbc.queryForObject(
            "SELECT COUNT(*) FROM projects " +
            "WHERE id = ? AND owner_id = ?",
            Integer.class,
            projectId,
            userId
        );

        if (owner == null || owner == 0) {
            return ResponseEntity.status(403)
                    .body("Only the project owner can add members");
        }

        Object memberValue = body.get("userId");

        if (memberValue == null) {
            return ResponseEntity.badRequest()
                    .body("User ID is required");
        }

        int memberId;

        try {
            memberId = Integer.parseInt(memberValue.toString());
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body("Invalid user ID");
        }

        Integer userExists = jdbc.queryForObject(
            "SELECT COUNT(*) FROM users WHERE id = ?",
            Integer.class,
            memberId
        );

        if (userExists == null || userExists == 0) {
            return ResponseEntity.badRequest()
                    .body("Registered user not found");
        }

        jdbc.update(
            "INSERT OR IGNORE INTO project_members " +
            "(project_id, user_id, role) VALUES (?, ?, 'MEMBER')",
            projectId,
            memberId
        );

        return ResponseEntity.ok(
            "Project member added successfully"
        );
    }
}
