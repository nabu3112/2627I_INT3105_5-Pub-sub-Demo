package vn.edu.pubsub;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class Database {
    private static final String DB_URL = buildUrl();
    private static final String DB_USER = System.getenv().getOrDefault("MYSQL_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("MYSQL_PASSWORD", "root");
    private static volatile boolean schemaReady;

    private Database() {}

    private static String buildUrl() {
        String host = System.getenv().getOrDefault("MYSQL_HOST", "localhost");
        String port = System.getenv().getOrDefault("MYSQL_PORT", "3306");
        String database = System.getenv().getOrDefault("MYSQL_DATABASE", "pubsub");
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    private static Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        if (!schemaReady) {
            synchronized (Database.class) {
                if (!schemaReady) {
                    try {
                        createSchema(connection);
                        schemaReady = true;
                    } catch (SQLException e) {
                        connection.close();
                        throw e;
                    }
                }
            }
        }
        return connection;
    }

    private static void createSchema(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS registration_events (
                        event_id VARCHAR(64) PRIMARY KEY,
                        student_id VARCHAR(64) NOT NULL,
                        course_id VARCHAR(64) NOT NULL,
                        credits INT NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS tuition_events (
                        event_id VARCHAR(64) PRIMARY KEY,
                        student_id VARCHAR(64) NOT NULL,
                        amount BIGINT NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS email_events (
                        event_id VARCHAR(64) PRIMARY KEY
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS timetable_events (
                        event_id VARCHAR(64) PRIMARY KEY,
                        student_id VARCHAR(64) NOT NULL,
                        course_id VARCHAR(64) NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS statistics_events (
                        event_id VARCHAR(64) PRIMARY KEY,
                        student_id VARCHAR(64) NOT NULL,
                        course_id VARCHAR(64) NOT NULL,
                        UNIQUE KEY uq_statistics_student_course (student_id, course_id)
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                    """);
        }
    }

    public static void saveRegistration(EventMessage event) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO registration_events(event_id, student_id, course_id, credits) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, event.eventId());
            ps.setString(2, event.studentId());
            ps.setString(3, event.courseId());
            ps.setInt(4, event.credits());
            ps.executeUpdate();
        }
    }

    public static Optional<EventMessage> findRegistration(String eventId) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "SELECT event_id, student_id, course_id, credits FROM registration_events WHERE event_id = ?")) {
            ps.setString(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new EventMessage(
                        rs.getString("event_id"), rs.getString("student_id"),
                        rs.getString("course_id"), rs.getInt("credits")));
            }
        }
    }

    public static List<EventMessage> listRegistrations() throws SQLException {
        List<EventMessage> events = new ArrayList<>();
        try (Connection c = open(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT event_id, student_id, course_id, credits FROM registration_events ORDER BY created_at")) {
            while (rs.next()) {
                events.add(new EventMessage(rs.getString("event_id"), rs.getString("student_id"),
                        rs.getString("course_id"), rs.getInt("credits")));
            }
        }
        return events;
    }

    public static boolean applyTuitionOnce(EventMessage event, long unitPrice) throws SQLException {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT IGNORE INTO tuition_events(event_id, student_id, amount) VALUES (?, ?, ?)")) {
                ps.setString(1, event.eventId());
                ps.setString(2, event.studentId());
                ps.setLong(3, Math.multiplyExact((long) event.credits(), unitPrice));
                boolean inserted = ps.executeUpdate() == 1;
                c.commit();
                return inserted;
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException sqlException) throw sqlException;
                throw new SQLException("Không cập nhật được học phí.", e);
            }
        }
    }

    public static long tuitionTotal(String studentId) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(amount), 0) FROM tuition_events WHERE student_id = ?")) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public static boolean markEmailOnce(String eventId) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "INSERT IGNORE INTO email_events(event_id) VALUES (?)")) {
            ps.setString(1, eventId);
            return ps.executeUpdate() == 1;
        }
    }

    public static boolean addToTimetableOnce(EventMessage event) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "INSERT IGNORE INTO timetable_events(event_id, student_id, course_id) VALUES (?, ?, ?)")) {
            ps.setString(1, event.eventId());
            ps.setString(2, event.studentId());
            ps.setString(3, event.courseId());
            return ps.executeUpdate() == 1;
        }
    }

    public static List<String> timetable(String studentId) throws SQLException {
        List<String> courses = new ArrayList<>();
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "SELECT course_id FROM timetable_events WHERE student_id = ? ORDER BY event_id")) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) courses.add(rs.getString(1));
            }
        }
        return courses;
    }

    public static boolean addStatisticsOnce(EventMessage event) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "INSERT IGNORE INTO statistics_events(event_id, student_id, course_id) VALUES (?, ?, ?)")) {
            ps.setString(1, event.eventId());
            ps.setString(2, event.studentId());
            ps.setString(3, event.courseId());
            return ps.executeUpdate() == 1;
        }
    }

    public static long studentCount(String courseId) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(DISTINCT student_id) FROM statistics_events WHERE course_id = ?")) {
            ps.setString(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
