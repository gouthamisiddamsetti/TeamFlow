package TeamFlow;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import jakarta.servlet.http.HttpSession;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JdbcTemplate jdbc;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AuthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // SIGNUP API
    @PostMapping("/signup")
    public ResponseEntity<?> signup(
            @RequestBody Map<String, String> data) {

        String name = data.get("name");
        String email = data.get("email");
        String password = data.get("password");

        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.length() < 8) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Name, email and a password of at least 8 characters are required"));
        }

        Integer existingUser = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Integer.class, email.trim()
        );

        if (existingUser != null && existingUser > 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Email already registered"));
        }

        String hashedPassword = passwordEncoder.encode(password);

        jdbc.update(
                "INSERT INTO users (name, email, role, password) VALUES (?, ?, 'MEMBER', ?)",
                name.trim(), email.trim().toLowerCase(), hashedPassword
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Signup successful. Please log in."));
    }

    // LOGIN API
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> data,
            HttpSession session) {

        String email = data.get("email");
        String password = data.get("password");

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email and password are required"));
        }

        var users = jdbc.queryForList(
                "SELECT id, name, email, role, password FROM users WHERE email = ?",
                email.trim().toLowerCase()
        );

        if (users.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        Map<String, Object> user = users.get(0);
        String storedPassword = (String) user.get("password");

        if (storedPassword == null
                || !passwordEncoder.matches(password, storedPassword)) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        session.setAttribute("userId", user.get("id"));

        return ResponseEntity.ok(Map.of(
                "message", "Login successful",
                "user", Map.of(
                        "id", user.get("id"),
                        "name", user.get("name"),
                        "email", user.get("email"),
                        "role", user.get("role")
                )
        ));
    }

    // GET CURRENT LOGGED-IN USER
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {

        Object userId = session.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in"));
        }

        var users = jdbc.queryForList(
                "SELECT id, name, email, role FROM users WHERE id = ?",
                userId
        );

        if (users.isEmpty()) {
            session.invalidate();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "User not found"));
        }

        return ResponseEntity.ok(users.get(0));
    }

    // LOGOUT API
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();

        return ResponseEntity.ok(
                Map.of("message", "Logout successful")
        );
    }
}
