
package TeamFlow;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ProjectOwnershipMigration implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    public ProjectOwnershipMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {

        List<Map<String, Object>> columns =
                jdbc.queryForList("PRAGMA table_info(projects)");

        boolean ownerColumnExists = columns.stream()
                .anyMatch(column ->
                        "owner_id".equals(column.get("name")));

        if (!ownerColumnExists) {
            jdbc.execute(
                "ALTER TABLE projects ADD COLUMN owner_id INTEGER"
            );
        }

        // Preserve the existing project ownership.
        jdbc.update(
            "UPDATE projects SET owner_id = ? " +
            "WHERE id = ? AND owner_id IS NULL " +
            "AND EXISTS (SELECT 1 FROM users WHERE id = ?)",
            2, 2, 2
        );

        // Add every project owner to the project_members table.
        jdbc.update(
            "INSERT OR IGNORE INTO project_members " +
            "(project_id, user_id, role) " +
            "SELECT id, owner_id, 'OWNER' " +
            "FROM projects WHERE owner_id IS NOT NULL"
        );

        System.out.println(
            "TeamFlow: Project ownership and membership migration completed."
        );
    }
}
