package TeamFlow;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

@Configuration
public class UserSchemaMigration {

    @Bean
    public ApplicationRunner migrateUserSchema(JdbcTemplate jdbc) {
        return args -> {

            List<Map<String, Object>> columns =
                jdbc.queryForList("PRAGMA table_info(users)");

            boolean passwordExists = columns.stream()
                .anyMatch(column ->
                    "password".equalsIgnoreCase(
                        String.valueOf(column.get("name"))
                    )
                );

            if (!passwordExists) {
                jdbc.execute(
                    "ALTER TABLE users ADD COLUMN password TEXT"
                );

                System.out.println(
                    "Password column added successfully!"
                );
            } else {
                System.out.println(
                    "Password column already exists!"
                );
            }

            System.out.println(
                "TeamFlow user database migration completed!"
            );
        };
    }
}
