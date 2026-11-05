package TeamFlow;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class NotificationBackgroundProcessor {

    private final JdbcTemplate jdbc;

    private static final int MAX_ATTEMPTS = 3;
    private static final int BATCH_SIZE = 10;

    public NotificationBackgroundProcessor(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Process pending notifications every 5 seconds
    @Scheduled(fixedDelay = 5000)
    public void processPendingNotifications() {

        List<Map<String, Object>> notifications;

        try {
            notifications = jdbc.queryForList(
                "SELECT id, message, attempts " +
                "FROM notifications " +
                "WHERE status = 'PENDING' " +
                "ORDER BY created_at ASC LIMIT ?",
                BATCH_SIZE
            );

        } catch (Exception e) {
            System.err.println(
                "Unable to fetch notifications: " + e.getMessage()
            );
            return;
        }

        for (Map<String, Object> notification : notifications) {

            int id = ((Number) notification.get("id")).intValue();

            int attempts =
                ((Number) notification.get("attempts")).intValue();

            try {
                processNotification(notification);

                jdbc.update(
                    "UPDATE notifications " +
                    "SET status = 'SENT', attempts = attempts + 1 " +
                    "WHERE id = ? AND status = 'PENDING'",
                    id
                );

                System.out.println(
                    "Notification " + id + " processed successfully."
                );

            } catch (Exception e) {

                int updatedAttempts = attempts + 1;

                String newStatus =
                    updatedAttempts >= MAX_ATTEMPTS
                        ? "FAILED"
                        : "PENDING";

                try {
                    jdbc.update(
                        "UPDATE notifications " +
                        "SET attempts = ?, status = ? WHERE id = ?",
                        updatedAttempts,
                        newStatus,
                        id
                    );

                    System.err.println(
                        "Notification " + id +
                        " failed. Attempt: " + updatedAttempts +
                        ". Status: " + newStatus
                    );

                } catch (Exception updateError) {
                    System.err.println(
                        "Unable to update notification: " +
                        updateError.getMessage()
                    );
                }
            }
        }
    }

    // Validate and process one notification
    private void processNotification(
            Map<String, Object> notification) {

        String message = (String) notification.get("message");

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                "Notification message cannot be empty"
            );
        }

        System.out.println(
            "Processing notification: " + message
        );
    }
}
