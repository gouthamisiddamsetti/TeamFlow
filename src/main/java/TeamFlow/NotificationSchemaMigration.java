package TeamFlow;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class NotificationSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public NotificationSchemaMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {

        // Read existing notification table columns
        List<Map<String, Object>> columns =
                jdbc.queryForList("PRAGMA table_info(notifications)");

        Set<String> existingColumns = new HashSet<>();

        for (Map<String, Object> column : columns) {
            existingColumns.add(column.get("name").toString());
        }

        // Add only missing columns
        if (!existingColumns.contains("user_id")) {
            jdbc.execute(
                "ALTER TABLE notifications ADD COLUMN user_id INTEGER"
            );
        }

        if (!existingColumns.contains("task_id")) {
            jdbc.execute(
                "ALTER TABLE notifications ADD COLUMN task_id INTEGER"
            );
        }

        if (!existingColumns.contains("type")) {
            jdbc.execute(
                "ALTER TABLE notifications ADD COLUMN type TEXT NOT NULL DEFAULT 'GENERAL'"
            );
        }

        if (!existingColumns.contains("is_read")) {
            jdbc.execute(
                "ALTER TABLE notifications ADD COLUMN is_read INTEGER NOT NULL DEFAULT 0"
            );
        }

        // Improve notification query performance
        jdbc.execute(
            "CREATE INDEX IF NOT EXISTS idx_notifications_user " +
            "ON notifications(user_id)"
        );

        jdbc.execute(
            "CREATE INDEX IF NOT EXISTS idx_notifications_task " +
            "ON notifications(task_id)"
        );

        jdbc.execute(
            "CREATE INDEX IF NOT EXISTS idx_notifications_read " +
            "ON notifications(is_read)"
        );

        System.out.println(
            "TeamFlow notification database migration completed!"
        );
    }
}
