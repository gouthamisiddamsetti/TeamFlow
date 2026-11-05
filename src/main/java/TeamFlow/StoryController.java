
package TeamFlow;

import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stories")
public class StoryController {

    private final JdbcTemplate jdbc;

    public StoryController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Create a story inside a project where the user is a member
    @PostMapping
    public ResponseEntity<String> createStory(
            @RequestBody Map<String, String> story,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        String projectIdValue = story.get("projectId");
        String title = story.get("title");

        if (projectIdValue == null || title == null || title.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Project ID and story title are required");
        }

        int projectId;

        try {
            projectId = Integer.parseInt(projectIdValue);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Invalid project ID");
        }

        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM project_members " +
            "WHERE project_id = ? AND user_id = ?",
            Integer.class,
            projectId,
            userId
        );

        if (count == null || count == 0) {
            return ResponseEntity.status(403)
                    .body("You are not a member of this project");
        }

        jdbc.update(
            "INSERT INTO user_stories " +
            "(project_id, title, description, priority) VALUES (?, ?, ?, ?)",
            projectId,
            title,
            story.get("description"),
            story.getOrDefault("priority", "MEDIUM")
        );

        return ResponseEntity.ok("User story created successfully");
    }

    // View all stories belonging to projects where user is a member
    @GetMapping
    public List<Map<String, Object>> getAllStories(HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        return jdbc.queryForList(
            "SELECT DISTINCT s.* FROM user_stories s " +
            "JOIN project_members pm ON s.project_id = pm.project_id " +
            "WHERE pm.user_id = ? ORDER BY s.id DESC",
            userId
        );
    }

    // View stories of a project where user is a member
    @GetMapping("/project/{projectId}")
    public List<Map<String, Object>> getStoriesByProject(
            @PathVariable int projectId,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        return jdbc.queryForList(
            "SELECT s.* FROM user_stories s " +
            "JOIN project_members pm ON s.project_id = pm.project_id " +
            "WHERE s.project_id = ? AND pm.user_id = ?",
            projectId,
            userId
        );
    }

    // Update stories belonging to projects where user is a member
    @PutMapping("/{id}")
    public ResponseEntity<String> updateStory(
            @PathVariable int id,
            @RequestBody Map<String, String> story,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        int rows = jdbc.update(
            "UPDATE user_stories SET title = ?, description = ?, priority = ? " +
            "WHERE id = ? AND EXISTS (" +
            "SELECT 1 FROM project_members pm " +
            "WHERE pm.project_id = user_stories.project_id " +
            "AND pm.user_id = ?)",
            story.get("title"),
            story.get("description"),
            story.get("priority"),
            id,
            userId
        );

        if (rows == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok("User story updated successfully");
    }

    // Delete stories belonging to projects where user is a member
    // Delete a story and its related tasks and notifications
@DeleteMapping("/{id}")
@Transactional
public ResponseEntity<String> deleteStory(
        @PathVariable int id,
        HttpSession session) {

    Integer userId = ((Number) session.getAttribute("userId")).intValue();

    // Verify project membership
    Integer storyCount = jdbc.queryForObject(
        "SELECT COUNT(*) FROM user_stories s " +
        "JOIN project_members pm ON s.project_id = pm.project_id " +
        "WHERE s.id = ? AND pm.user_id = ?",
        Integer.class,
        id,
        userId
    );

    if (storyCount == null || storyCount == 0) {
        return ResponseEntity.notFound().build();
    }

    // Delete notifications associated with tasks in this story
    jdbc.update(
        "DELETE FROM notifications WHERE task_id IN " +
        "(SELECT id FROM tasks WHERE story_id = ?)",
        id
    );

    // Delete all tasks belonging to this story
    jdbc.update(
        "DELETE FROM tasks WHERE story_id = ?",
        id
    );

    // Delete the story
    jdbc.update(
        "DELETE FROM user_stories WHERE id = ?",
        id
    );

    return ResponseEntity.ok("Story deleted successfully");
}
}
