
package TeamFlow;

import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final JdbcTemplate jdbc;
    private final NotificationService notificationService;

    public TaskController(
            JdbcTemplate jdbc,
            NotificationService notificationService) {
        this.jdbc = jdbc;
        this.notificationService = notificationService;
    }

    // Create a task inside a project where the user is a member
    @PostMapping
    public ResponseEntity<String> createTask(
            @RequestBody Map<String, String> task,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        String storyIdValue = task.get("storyId");
        String title = task.get("title");

        if (storyIdValue == null || title == null || title.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Story ID and task title are required");
        }

        int storyId;

        try {
            storyId = Integer.parseInt(storyIdValue);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Invalid story ID");
        }

        // Verify project membership
        List<Map<String, Object>> projectRows = jdbc.queryForList(
            "SELECT s.project_id FROM user_stories s " +
            "JOIN project_members pm ON s.project_id = pm.project_id " +
            "WHERE s.id = ? AND pm.user_id = ?",
            storyId,
            userId
        );

        if (projectRows.isEmpty()) {
            return ResponseEntity.status(403)
                    .body("You cannot add a task to this story");
        }

        int projectId = ((Number) projectRows.get(0).get("project_id")).intValue();

        Integer assignedTo = null;
        String assignedToValue = task.get("assignedTo");

        if (assignedToValue != null && !assignedToValue.isBlank()) {
            try {
                assignedTo = Integer.valueOf(assignedToValue);
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body("Invalid assignee ID");
            }

            // Assignee must belong to the same project
            Integer memberCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM project_members " +
                "WHERE project_id = ? AND user_id = ?",
                Integer.class,
                projectId,
                assignedTo
            );

            if (memberCount == null || memberCount == 0) {
                return ResponseEntity.badRequest()
                        .body("Assignee is not a member of this project");
            }
        }

        Integer taskId = jdbc.queryForObject(
            "INSERT INTO tasks " +
            "(story_id, title, description, status, due_date, assigned_to) " +
            "VALUES (?, ?, ?, ?, ?, ?) RETURNING id",
            Integer.class,
            storyId,
            title,
            task.get("description"),
            task.getOrDefault("status", "TODO"),
            task.get("dueDate"),
            assignedTo
        );

        if (assignedTo != null) {
            notificationService.createNotification(
                assignedTo,
                taskId,
                "TASK_CREATED",
                "A new task has been assigned to you: " + title
            );
        }

        return ResponseEntity.ok("Task created successfully");
    }

    // View tasks with assigned member names
    @GetMapping
    public List<Map<String, Object>> getTasks(HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        return jdbc.queryForList(
            "SELECT DISTINCT t.*, u.name AS assigned_name " +
            "FROM tasks t " +
            "JOIN user_stories s ON t.story_id = s.id " +
            "JOIN project_members pm ON s.project_id = pm.project_id " +
            "LEFT JOIN users u ON t.assigned_to = u.id " +
            "WHERE pm.user_id = ? ORDER BY t.id DESC",
            userId
        );
    }

    // View tasks of a particular story with assigned member names
    @GetMapping("/story/{storyId}")
    public List<Map<String, Object>> getTasksByStory(
            @PathVariable int storyId,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        return jdbc.queryForList(
            "SELECT t.*, u.name AS assigned_name " +
            "FROM tasks t " +
            "JOIN user_stories s ON t.story_id = s.id " +
            "JOIN project_members pm ON s.project_id = pm.project_id " +
            "LEFT JOIN users u ON t.assigned_to = u.id " +
            "WHERE t.story_id = ? AND pm.user_id = ?",
            storyId,
            userId
        );
    }

    // Update a task in a project where the user is a member
    @PutMapping("/{id}")
    public ResponseEntity<String> updateTask(
            @PathVariable int id,
            @RequestBody Map<String, String> task,
            HttpSession session) {

        Integer userId = ((Number) session.getAttribute("userId")).intValue();

        List<Map<String, Object>> existingTasks = jdbc.queryForList(
            "SELECT t.title, t.status, t.assigned_to, " +
            "t.description, t.due_date, s.project_id " +
            "FROM tasks t " +
            "JOIN user_stories s ON t.story_id = s.id " +
            "JOIN project_members pm ON s.project_id = pm.project_id " +
            "WHERE t.id = ? AND pm.user_id = ?",
            id,
            userId
        );

        if (existingTasks.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> existingTask = existingTasks.get(0);

        String oldTitle = (String) existingTask.get("title");
        String oldStatus = (String) existingTask.get("status");
        String oldDescription = (String) existingTask.get("description");
        String oldDueDate = (String) existingTask.get("due_date");

        Object assignedValue = existingTask.get("assigned_to");

        Integer oldAssignedTo = assignedValue == null
                ? null
                : ((Number) assignedValue).intValue();

        int projectId = ((Number) existingTask.get("project_id")).intValue();

        String newTitle = task.getOrDefault("title", oldTitle);
        String newStatus = task.getOrDefault("status", oldStatus);
        String newDescription = task.getOrDefault("description", oldDescription);
        String newDueDate = task.getOrDefault("dueDate", oldDueDate);

        Integer newAssignedTo = oldAssignedTo;

        if (task.containsKey("assignedTo")) {

            String assignedToValue = task.get("assignedTo");

            if (assignedToValue == null || assignedToValue.isBlank()) {
                newAssignedTo = null;
            } else {

                try {
                    newAssignedTo = Integer.valueOf(assignedToValue);
                } catch (NumberFormatException e) {
                    return ResponseEntity.badRequest()
                            .body("Invalid assignee ID");
                }

                Integer memberCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM project_members " +
                    "WHERE project_id = ? AND user_id = ?",
                    Integer.class,
                    projectId,
                    newAssignedTo
                );

                if (memberCount == null || memberCount == 0) {
                    return ResponseEntity.badRequest()
                            .body("Assignee is not a member of this project");
                }
            }
        }

        int rows = jdbc.update(
            "UPDATE tasks SET title = ?, description = ?, " +
            "status = ?, due_date = ?, assigned_to = ? " +
            "WHERE id = ?",
            newTitle,
            newDescription,
            newStatus,
            newDueDate,
            newAssignedTo,
            id
        );

        if (rows == 0) {
            return ResponseEntity.notFound().build();
        }

        // Notify existing assignee when task status changes
        if (oldAssignedTo != null && !newStatus.equals(oldStatus)) {
            notificationService.createNotification(
                oldAssignedTo,
                id,
                "TASK_UPDATE",
                "Your task '" + newTitle +
                "' status changed from " + oldStatus +
                " to " + newStatus
            );
        }

        // Notify new assignee when task is reassigned
        if (newAssignedTo != null &&
                !Objects.equals(oldAssignedTo, newAssignedTo)) {

            notificationService.createNotification(
                newAssignedTo,
                id,
                "TASK_ASSIGNED",
                "A task has been assigned to you: " + newTitle
            );
        }

        return ResponseEntity.ok("Task updated successfully");
    }

    // Delete a task only if the user belongs to its project
    // Delete a task and its related notifications
@DeleteMapping("/{id}")
@Transactional
public ResponseEntity<String> deleteTask(
        @PathVariable int id,
        HttpSession session) {

    Integer userId = ((Number) session.getAttribute("userId")).intValue();

    // Verify that the user belongs to the task's project
    Integer taskCount = jdbc.queryForObject(
        "SELECT COUNT(*) FROM tasks t " +
        "JOIN user_stories s ON t.story_id = s.id " +
        "JOIN project_members pm ON s.project_id = pm.project_id " +
        "WHERE t.id = ? AND pm.user_id = ?",
        Integer.class,
        id,
        userId
    );

    if (taskCount == null || taskCount == 0) {
        return ResponseEntity.notFound().build();
    }

    // Delete notifications associated with this task first
    jdbc.update(
        "DELETE FROM notifications WHERE task_id = ?",
        id
    );

    // Delete the task
    jdbc.update(
        "DELETE FROM tasks WHERE id = ?",
        id
    );

    return ResponseEntity.ok("Task deleted successfully");
}
}
