
package TeamFlow;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import jakarta.servlet.http.HttpSession;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Get the logged-in user's ID
    private int getLoggedInUserId(HttpSession session) {
        return ((Number) session.getAttribute("userId")).intValue();
    }

    // 1. Create a notification for the logged-in user
    @PostMapping
    public ResponseEntity<String> createNotification(
            @RequestBody Map<String, String> notification,
            HttpSession session) {

        int userId = getLoggedInUserId(session);

        String taskIdValue = notification.get("taskId");

        Integer taskId = (taskIdValue == null || taskIdValue.isBlank())
                ? null : Integer.valueOf(taskIdValue);

        String type = notification.getOrDefault("type", "GENERAL");
        String message = notification.get("message");

        if (message == null || message.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Message is required");
        }

        notificationService.createNotification(
                userId, taskId, type, message
        );

        return ResponseEntity.ok(
                "Notification created successfully"
        );
    }

    // 2. Get only the logged-in user's notifications
    @GetMapping
    public List<Map<String, Object>> getAllNotifications(
            HttpSession session) {

        int userId = getLoggedInUserId(session);

        return notificationService.getUserNotifications(userId);
    }

    // 3. Get notifications for the logged-in user
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserNotifications(
            @PathVariable int userId,
            HttpSession session) {

        int loggedInUserId = getLoggedInUserId(session);

        if (userId != loggedInUserId) {
            return ResponseEntity.status(403)
                    .body("You cannot access another user's notifications");
        }

        return ResponseEntity.ok(
                notificationService.getUserNotifications(loggedInUserId)
        );
    }

    // 4. Get unread notification count
    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<?> getUnreadCount(
            @PathVariable int userId,
            HttpSession session) {

        int loggedInUserId = getLoggedInUserId(session);

        if (userId != loggedInUserId) {
            return ResponseEntity.status(403)
                    .body("You cannot access another user's notifications");
        }

        return ResponseEntity.ok(
                Map.of(
                    "unreadCount",
                    notificationService.getUnreadCount(loggedInUserId)
                )
        );
    }

    // 5. Mark only the logged-in user's notification as read
    @PutMapping("/{id}/read")
    public ResponseEntity<String> markAsRead(
            @PathVariable int id,
            HttpSession session) {

        int userId = getLoggedInUserId(session);

        boolean updated = notificationService.markAsRead(id, userId);

        if (!updated) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                "Notification marked as read"
        );
    }
}
