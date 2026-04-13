-- Seed data for reviewers: test@example.com / password123 (hash via pgcrypto crypt — not plaintext in DB).
-- Requires migrations 001–003 (pgcrypto available). Destructive: truncates users, projects, tasks.

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

TRUNCATE TABLE tasks, projects, users CASCADE;

INSERT INTO users (id, name, email, password_hash, created_at, updated_at) VALUES
    ('00000000-0000-0000-0000-000000000001',
     'Test User',
     'test@example.com',
     crypt('password123', gen_salt('bf', 10)),
     CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP);

INSERT INTO projects (id, name, description, owner_id, created_at) VALUES
    ('10000000-0000-0000-0000-000000000001',
     'Demo project',
     'Seeded for assignment review.',
     '00000000-0000-0000-0000-000000000001',
     CURRENT_TIMESTAMP);

INSERT INTO tasks (id, title, description, status, priority, project_id, assignee_id, creator_id, due_date, created_at, updated_at)
VALUES
    ('20000000-0000-0000-0000-000000000001',
     'Backlog item',
     'Seeded TODO task.',
     'TODO',
     'HIGH',
     '10000000-0000-0000-0000-000000000001',
     NULL,
     '00000000-0000-0000-0000-000000000001',
     CURRENT_DATE + 7,
     CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP),
    ('20000000-0000-0000-0000-000000000002',
     'In progress work',
     'Seeded IN_PROGRESS task.',
     'IN_PROGRESS',
     'MEDIUM',
     '10000000-0000-0000-0000-000000000001',
     NULL,
     '00000000-0000-0000-0000-000000000001',
     CURRENT_DATE + 3,
     CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP),
    ('20000000-0000-0000-0000-000000000003',
     'Done milestone',
     'Seeded DONE task.',
     'DONE',
     'LOW',
     '10000000-0000-0000-0000-000000000001',
     NULL,
     '00000000-0000-0000-0000-000000000001',
     CURRENT_DATE - 1,
     CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP);

COMMIT;
