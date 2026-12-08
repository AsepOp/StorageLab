-- Create lecturers table
CREATE TABLE IF NOT EXISTS lecturers (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL
);

-- Create courses table
CREATE TABLE IF NOT EXISTS courses (
    code TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    credit INTEGER,
    lecturer_id INTEGER,
    FOREIGN KEY (lecturer_id) REFERENCES lecturers(id)
);

-- Insert lecturers
INSERT OR REPLACE INTO lecturers VALUES (1, 'Ali');
INSERT OR REPLACE INTO lecturers VALUES (2, 'Ahmad');
INSERT OR REPLACE INTO lecturers VALUES (3, 'Aminah');

-- Insert courses
INSERT OR REPLACE INTO courses
VALUES ('MOB101', 'Mobile Programming', 3, 1);

INSERT OR REPLACE INTO courses
VALUES ('WEB101', 'Web Programming', 3, 2);

INSERT OR REPLACE INTO courses
VALUES ('PRJ401', 'Final Year Project', 6, 3);

INSERT OR REPLACE INTO courses
VALUES ('DBS101', 'Database Systems', 3, 1);

INSERT OR REPLACE INTO courses
VALUES ('NET101', 'Computer Networks', 3, 2);