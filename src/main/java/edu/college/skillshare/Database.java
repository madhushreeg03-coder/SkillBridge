
package edu.college.skillshare;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public final class Database {

    // Use Render's persistent storage when DB_PATH is configured.
    // Otherwise, use the existing local database.
    private static final String DB_PATH =
        System.getenv().getOrDefault(
            "DB_PATH",
            "data/skillshare.db"
        );

    private static final String URL =
        "jdbc:sqlite:" + Path.of(DB_PATH).toAbsolutePath();

    private Database() {}

    public static Connection getConnection() throws Exception {

        Connection c = DriverManager.getConnection(URL);

        try (Statement statement = c.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }

        return c;
    }

    public static void initialize() throws Exception {

        Path databasePath = Path.of(DB_PATH).toAbsolutePath();

        if (databasePath.getParent() != null) {
            Files.createDirectories(databasePath.getParent());
        }

        try (
            Connection c = getConnection();
            Statement s = c.createStatement()
        ) {

            s.execute("PRAGMA foreign_keys = ON");

            s.executeUpdate(
                "CREATE TABLE IF NOT EXISTS students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "email TEXT NOT NULL UNIQUE COLLATE NOCASE, " +
                "password_hash TEXT NOT NULL, " +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP)"
            );

            s.executeUpdate(
                "CREATE TABLE IF NOT EXISTS skills (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "owner_id INTEGER NOT NULL, " +
                "name TEXT NOT NULL, " +
                "description TEXT NOT NULL, " +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY(owner_id) REFERENCES students(id) ON DELETE CASCADE)"
            );

            s.executeUpdate(
                "CREATE TABLE IF NOT EXISTS course_requests (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "skill_id INTEGER NOT NULL, " +
                "requester_id INTEGER NOT NULL, " +
                "status TEXT NOT NULL DEFAULT 'PENDING' " +
                "CHECK(status IN ('PENDING','ACCEPTED','REJECTED')), " +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP, " +
                "UNIQUE(skill_id, requester_id), " +
                "FOREIGN KEY(skill_id) REFERENCES skills(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(requester_id) REFERENCES students(id) ON DELETE CASCADE)"
            );

            s.executeUpdate(
                "CREATE TABLE IF NOT EXISTS messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "request_id INTEGER NOT NULL, " +
                "sender_id INTEGER NOT NULL, " +
                "body TEXT NOT NULL, " +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY(request_id) REFERENCES course_requests(id) ON DELETE CASCADE, " +
                "FOREIGN KEY(sender_id) REFERENCES students(id) ON DELETE CASCADE)"
            );

            s.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_messages_request " +
                "ON messages(request_id, id)"
            );

            s.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_requests_owner " +
                "ON course_requests(skill_id, status)"
            );
        }
    }
}
