package com.speakup.services;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class SQLiteConnectionService {
    private static String databaseUrl;

    private SQLiteConnectionService() {
    }

    public static Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(databaseUrl());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 10000");
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("PRAGMA synchronous = NORMAL");
        }
        return connection;
    }

    public static String databaseUrl() {
        if (databaseUrl != null) {
            return databaseUrl;
        }
        Path rootDb = Paths.get("speakup.db");
        databaseUrl = Files.exists(rootDb)
                ? "jdbc:sqlite:" + rootDb
                : "jdbc:sqlite:" + Paths.get("..", "speakup.db");
        return databaseUrl;
    }
}
