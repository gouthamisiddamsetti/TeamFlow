
-- ==========================================
-- TEAMFLOW DATABASE SCHEMA
-- Agile Project Management Tool
-- ==========================================

-- 1. PROJECTS TABLE
CREATE TABLE IF NOT EXISTS projects (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    description TEXT,
    status TEXT DEFAULT 'ACTIVE',
    created_at TEXT DEFAULT CURRENT_TIMESTAMP
);


-- 2. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    role TEXT DEFAULT 'MEMBER',
    password TEXT
);


-- 3. USER STORIES TABLE
CREATE TABLE IF NOT EXISTS user_stories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id INTEGER NOT NULL,
    title TEXT NOT NULL,
    description TEXT,
    priority TEXT DEFAULT 'MEDIUM',
    FOREIGN KEY (project_id) REFERENCES projects(id)
);


-- 4. TASKS TABLE
CREATE TABLE IF NOT EXISTS tasks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    story_id INTEGER NOT NULL,
    title TEXT NOT NULL,
    description TEXT,
    status TEXT DEFAULT 'TODO',
    assigned_to INTEGER,
    due_date TEXT,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (story_id) REFERENCES user_stories(id),
    FOREIGN KEY (assigned_to) REFERENCES users(id)
);


-- 5. NOTIFICATIONS TABLE
CREATE TABLE IF NOT EXISTS notifications (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    message TEXT NOT NULL,
    status TEXT DEFAULT 'PENDING',
    attempts INTEGER DEFAULT 0,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    user_id INTEGER,
    task_id INTEGER,
    type TEXT NOT NULL DEFAULT 'GENERAL',
    is_read INTEGER NOT NULL DEFAULT 0
);


-- ==========================================
-- DATABASE INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_stories_project
ON user_stories(project_id);

CREATE INDEX IF NOT EXISTS idx_tasks_story
ON tasks(story_id);

CREATE INDEX IF NOT EXISTS idx_tasks_status
ON tasks(status);

CREATE INDEX IF NOT EXISTS idx_notifications_status
ON notifications(status);

CREATE INDEX IF NOT EXISTS idx_notifications_user
ON notifications(user_id);

CREATE INDEX IF NOT EXISTS idx_notifications_task
ON notifications(task_id);

CREATE INDEX IF NOT EXISTS idx_notifications_read
ON notifications(is_read);

CREATE INDEX IF NOT EXISTS idx_users_email
ON users(email);
-- ==========================================
-- 6. PROJECT MEMBERS TABLE
-- ==========================================

CREATE TABLE IF NOT EXISTS project_members (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id INTEGER NOT NULL,
    user_id INTEGER NOT NULL,
    role TEXT DEFAULT 'MEMBER',
    joined_at TEXT DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (project_id)
        REFERENCES projects(id) ON DELETE CASCADE,

    FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE,

    UNIQUE(project_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_project_members_project
ON project_members(project_id);

CREATE INDEX IF NOT EXISTS idx_project_members_user
ON project_members(user_id);

-- ==========================================
-- END OF TEAMFLOW DATABASE SCHEMA
-- ==========================================
