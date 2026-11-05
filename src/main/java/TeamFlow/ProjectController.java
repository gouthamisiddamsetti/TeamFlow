package TeamFlow;

import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final JdbcTemplate jdbc;

    public ProjectController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Create a project for the logged-in user
    @PostMapping
    public ResponseEntity<String> createProject(
            @RequestBody Map<String, String> project,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        String name = project.get("name");

        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Project name is required");
        }

        jdbc.update(
            "INSERT INTO projects (name, description, owner_id) VALUES (?, ?, ?)",
            name,
            project.get("description"),
            userId
        );

        // Add the project owner to the project_members table
        Integer projectId = jdbc.queryForObject(
            "SELECT id FROM projects WHERE owner_id = ? AND name = ? ORDER BY id DESC LIMIT 1",
            Integer.class,
            userId,
            name
        );

        jdbc.update(
            "INSERT OR IGNORE INTO project_members (project_id, user_id, role) " +
            "VALUES (?, ?, 'OWNER')",
            projectId,
            userId
        );

        return ResponseEntity.ok("Project created successfully");
    }

    // View all projects where the logged-in user is a member
    @GetMapping
    public List<Map<String, Object>> getProjects(HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        return jdbc.queryForList(
            "SELECT DISTINCT p.* FROM projects p " +
            "JOIN project_members pm ON p.id = pm.project_id " +
            "WHERE pm.user_id = ? ORDER BY p.id DESC",
            userId
        );
    }

    // View one project if the logged-in user is a member
    @GetMapping("/{id}")
    public ResponseEntity<?> getProject(
            @PathVariable int id,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        List<Map<String, Object>> result = jdbc.queryForList(
            "SELECT p.* FROM projects p " +
            "JOIN project_members pm ON p.id = pm.project_id " +
            "WHERE p.id = ? AND pm.user_id = ?",
            id,
            userId
        );

        if (result.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(result.get(0));
    }

    // Only the project owner can update the project
    @PutMapping("/{id}")
    public ResponseEntity<String> updateProject(
            @PathVariable int id,
            @RequestBody Map<String, String> project,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        int rows = jdbc.update(
            "UPDATE projects SET name = ?, description = ? " +
            "WHERE id = ? AND owner_id = ?",
            project.get("name"),
            project.get("description"),
            id,
            userId
        );

        if (rows == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok("Project updated successfully");
    }

    // Only the project owner can delete the project
    // Delete project and all its related records
@DeleteMapping("/{id}")
@Transactional
public ResponseEntity<String> deleteProject(
        @PathVariable int id,
        HttpSession session) {

    Integer userId = ((Number) session.getAttribute("userId")).intValue();

    // Verify that the logged-in user owns this project
    Integer ownerCount = jdbc.queryForObject(
        "SELECT COUNT(*) FROM projects WHERE id = ? AND owner_id = ?",
        Integer.class,
        id,
        userId
    );

    if (ownerCount == null || ownerCount == 0) {
        return ResponseEntity.notFound().build();
    }

    // Delete notifications associated with this project's tasks
    jdbc.update(
        "DELETE FROM notifications WHERE task_id IN (" +
        "SELECT t.id FROM tasks t " +
        "JOIN user_stories s ON t.story_id = s.id " +
        "WHERE s.project_id = ?)",
        id
    );

    // Delete all tasks belonging to this project's stories
    jdbc.update(
        "DELETE FROM tasks WHERE story_id IN (" +
        "SELECT id FROM user_stories WHERE project_id = ?)",
        id
    );

    // Delete all user stories belonging to this project
    jdbc.update(
        "DELETE FROM user_stories WHERE project_id = ?",
        id
    );

    // Delete project memberships
    jdbc.update(
        "DELETE FROM project_members WHERE project_id = ?",
        id
    );

    // Finally, delete the project
    jdbc.update(
        "DELETE FROM projects WHERE id = ? AND owner_id = ?",
        id,
        userId
    );

    return ResponseEntity.ok("Project deleted successfully");
}
}