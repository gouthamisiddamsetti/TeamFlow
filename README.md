# TeamFlow – Agile Project Management Tool

A full-stack Agile Project Management application designed for small teams to organize projects, user stories, and tasks in one place.

## 1. Project Overview

TeamFlow helps small teams plan and track their work using a simple Agile workflow. It provides a hierarchical structure:

**Project → User Story → Task**

Team members can collaborate on shared projects, create and manage stories, assign tasks, update task statuses, and receive notifications.

This project was developed as a full-stack internship assignment with a focus on backend API design, persistent storage, authentication, team collaboration, and background processing.

## 2. Features

- **User authentication:** Signup, login, logout, and session-based access control.
- **Password security:** Passwords are stored using BCrypt hashing.
- **Project management:** Create and view projects.
- **Team collaboration:** Add members to projects and view shared project work.
- **User stories:** Create and organize stories under projects.
- **Task management:** Create, view, update, and delete tasks.
- **Task assignment:** Assign tasks to project members.
- **Kanban board:** View tasks by status, including To Do, In Progress, Review, and Done.
- **Task details:** Display descriptions, assignees, due dates, and current status.
- **Notifications:** Generate notifications for relevant task events and track read status.
- **Background processing:** Process pending notifications asynchronously with retry handling.
- **API documentation:** Explore backend endpoints through Swagger UI.

## 3. Technology Stack

| Layer | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript |
| Backend | Java 17, Spring Boot 3.5.9 |
| Database | SQLite |
| Database access | Spring JDBC / JdbcTemplate |
| Authentication | Spring session-based authentication, BCrypt |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Build tool | Maven Wrapper |

## 4. Application Architecture

The application follows a layered client-server architecture.

```text
                  User / Team Member
                          |
                          v
                HTML, CSS, JavaScript
                          |
                          v
                    REST APIs
                          |
                          v
                 Spring Boot Backend
                          |
          +---------------+----------------+
          |               |                |
          v               v                v
    Controllers       Services        Authentication
          |               |                |
          +---------------+----------------+
                          |
                          v
                  JdbcTemplate / JDBC
                          |
                          v
                     SQLite DB

             Background Notification Processor
                          |
                          v
               Pending Notification Records
```

### Main backend components

- `ProjectController` – project operations and project membership access.
- `StoryController` – user story operations.
- `TaskController` – task operations, assignment, and status updates.
- `AuthController` – signup, login, current-user, and logout operations.
- `AuthenticationInterceptor` – protects authenticated API routes.
- `ProjectMemberController` – project membership operations.
- `NotificationController` – notification-related API operations.
- `NotificationService` – notification handling and status updates.
- `NotificationBackgroundProcessor` – scheduled background notification processing.

## 5. Database Design

TeamFlow uses SQLite for persistent storage.

### Main tables

| Table | Purpose |
|---|---|
| `users` | Stores user details and password hashes |
| `projects` | Stores project information and ownership |
| `project_members` | Connects users with projects and their roles |
| `user_stories` | Stores stories belonging to projects |
| `tasks` | Stores tasks belonging to user stories |
| `notifications` | Stores notification messages and processing status |

### Entity relationships

```text
Users
  |
  +------< Project Members >------ Projects
                                      |
                                      |
                                  User Stories
                                      |
                                      |
                                    Tasks
                                      |
                                      |
                                 Notifications
```

### Important relationships

- A project can contain multiple user stories.
- A user story belongs to a project.
- A user story can contain multiple tasks.
- A task can be assigned to a user.
- A project can have multiple members.
- Notifications can be associated with users and tasks.

Database indexes are used for frequently queried relationships and fields, including project membership, story-to-project relationships, task status, notification status, and user email.

## 6. API Documentation

The backend exposes REST APIs for authentication, projects, stories, tasks, project members, and notifications.

### Authentication

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/signup` | Register a user |
| POST | `/api/auth/login` | Authenticate a user |
| GET | `/api/auth/me` | Get the current authenticated user |
| POST | `/api/auth/logout` | Log out the current user |

### Projects

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/projects` | List projects accessible to the user |
| POST | `/api/projects` | Create a project |
| GET | `/api/projects/{id}` | Get project details |
| PUT | `/api/projects/{id}` | Update a project |
| DELETE | `/api/projects/{id}` | Delete a project |
| GET | `/api/projects/{id}/members` | List project members |

### User Stories

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/stories` | List accessible user stories |
| POST | `/api/stories` | Create a user story |
| GET | `/api/stories/{id}` | Get a user story |
| PUT | `/api/stories/{id}` | Update a user story |
| DELETE | `/api/stories/{id}` | Delete a user story |

### Tasks

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/tasks` | List accessible tasks |
| POST | `/api/tasks` | Create a task |
| GET | `/api/tasks/story/{storyId}` | List tasks under a story |
| PUT | `/api/tasks/{id}` | Update a task |
| DELETE | `/api/tasks/{id}` | Delete a task |

### Interactive API documentation

After starting the application, visit:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`

The Swagger interface provides an interactive way to inspect and try the documented API operations.

## 7. Asynchronous Background Workflow

TeamFlow includes a scheduled background notification processor.

### Workflow

1. A relevant task event creates a notification record with a pending status.
2. The background processor periodically checks for pending notifications.
3. It processes notifications in batches.
4. Successful processing updates the notification status to `SENT`.
5. If processing fails, the attempt count is incremented and the notification can be retried.
6. After the configured maximum of three attempts, the notification is marked `FAILED`.

### Failure handling

- Pending notifications remain stored in SQLite.
- Processing attempts are tracked.
- Failed notifications are not retried indefinitely.
- The final failure status makes unsuccessful processing identifiable.

**Implementation note:** The current background workflow simulates notification delivery through application-side processing/logging. It does not currently send real emails, SMS messages, or push notifications.

## 8. Security Considerations

- Passwords are hashed using BCrypt rather than stored as plain text.
- Authenticated API routes are protected using an authentication interceptor.
- Session-based authentication is used to identify logged-in users.
- Project access is scoped through project membership.
- Task assignment is validated against project membership.
- User-specific notification access is restricted.
- Database queries use parameterized operations through JdbcTemplate.

## 9. Setup and Installation

### Prerequisites

- Java 17
- Git
- A supported code editor such as Visual Studio Code

### Clone the repository

```bash
git clone https://github.com/YOUR-USERNAME/TeamFlow.git
cd TeamFlow
```

Replace `YOUR-USERNAME` with your GitHub username.

### Run the application

On Windows PowerShell:

```powershell
.\mvnw.cmd clean install
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
chmod +x mvnw
./mvnw clean install
./mvnw spring-boot:run
```

### Access the application

| Page | URL |
|---|---|
| Dashboard | `http://localhost:8080/` |
| Login | `http://localhost:8080/login.html` |
| Signup | `http://localhost:8080/signup.html` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/api-docs` |

The SQLite database is initialized and managed by the application's database configuration and schema/migration code. Preserve the database file when restarting the application if you want to retain existing records.

## 10. Design Decisions and Trade-offs

- **SQLite:** Selected because it is lightweight, persistent, and sufficient for a small-team assignment. A client-server database could be considered for larger deployments.
- **Spring JDBC:** JdbcTemplate provides direct SQL control without requiring a full ORM layer.
- **Session-based authentication:** Keeps authentication straightforward for a same-origin web application.
- **Scheduled notification processing:** Demonstrates asynchronous background work without requiring an external message broker.
- **Simple frontend:** HTML, CSS, and JavaScript keep the interface lightweight and easy to run with the Spring Boot application.

## 11. AI Usage

AI tools were used as development assistance for understanding requirements, debugging errors, reviewing implementation approaches, and improving documentation.

The application code and final implementation were reviewed and tested during development. AI assistance was used as a support tool, and implementation decisions were made with the assignment requirements in mind.

## 12. Future Improvements

- Add role-based permissions for project owners and members.
- Add task comments, activity history, and audit logs.
- Add search, filtering, sorting, and pagination.
- Add email or push notification delivery.
- Introduce a message queue for more robust background processing.
- Add automated unit and integration tests.
- Add Docker-based deployment.
- Improve responsive design and accessibility.
- Add project reports and progress analytics.

## 13. Project Status

The current application includes authentication, project and team membership management, user stories, task assignment, a Kanban-style task board, notifications, and scheduled background processing.

Further improvements and automated testing can be added as the project evolves.

---

**TeamFlow – Organize Work. Collaborate Better. Deliver Together.**