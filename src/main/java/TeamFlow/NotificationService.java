package TeamFlow;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final JdbcTemplate jdbc;

    public NotificationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Create a notification
    public void createNotification(
            Integer userId,
            Integer taskId,
            String type,
            String message) {

        jdbc.update(
            "INSERT INTO notifications " +
            "(user_id, task_id, type, message, status, is_read) " +
            "VALUES (?, ?, ?, ?, 'PENDING', 0)",
            userId,
            taskId,
            type,
            message
        );
    }

    // Get all notifications
    public List<Map<String, Object>> getAllNotifications() {

        return jdbc.queryForList(
            "SELECT * FROM notifications ORDER BY created_at DESC"
        );
    }

    // Get notifications for a particular user
    public List<Map<String, Object>> getUserNotifications(int userId) {

        return jdbc.queryForList(
            "SELECT * FROM notifications " +
            "WHERE user_id = ? ORDER BY created_at DESC",
            userId
        );
    }

    // Count unread notifications
    public int getUnreadCount(int userId) {

        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM notifications " +
            "WHERE user_id = ? AND is_read = 0",
            Integer.class,
            userId
        );

        return count == null ? 0 : count;
    }

    // Mark notification as read
    public boolean markAsRead(int id, int userId) {
    int rows = jdbc.update(
        "UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?",
        id, userId
    );

    return rows > 0;
}
}
