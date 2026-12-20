package dev.messyprincy.messyJournal.towns;

import dev.messyprincy.messyJournal.MessyJournal;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class TownBoardStorage {

    private final MessyJournal plugin;
    private Connection connection;

    public TownBoardStorage(MessyJournal plugin) {
        this.plugin = plugin;
    }

    public void initialize() throws SQLException, ClassNotFoundException {
        File databaseFile = new File(plugin.getDataFolder(), "town-boards.db");

        if (!plugin.getDataFolder().exists()
                && !plugin.getDataFolder().mkdirs()) {
            throw new SQLException("Could not create plugin data folder.");
        }

        Class.forName("org.sqlite.JDBC");
        connection = DriverManager.getConnection(
                "jdbc:sqlite:" + databaseFile.getAbsolutePath()
        );

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");

            statement.execute("""
                        CREATE TABLE IF NOT EXISTS town_board_posts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            town_id TEXT NOT NULL,
                            author_id TEXT NOT NULL,
                            title TEXT NOT NULL,
                            description TEXT NOT NULL,
                            category TEXT NOT NULL,
                            status TEXT NOT NULL,
                            created_at INTEGER NOT NULL,
                            updated_at INTEGER NOT NULL
                        )
                    """);

            statement.execute("""
                        CREATE INDEX IF NOT EXISTS idx_town_posts
                        ON town_board_posts(town_id, created_at)
                    """);

            statement.execute("""
                        CREATE TABLE IF NOT EXISTS town_board_replies (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            post_id INTEGER NOT NULL,
                            author_id TEXT NOT NULL,
                            content TEXT NOT NULL,
                            created_at INTEGER NOT NULL,
                            FOREIGN KEY(post_id)
                                REFERENCES town_board_posts(id)
                                ON DELETE CASCADE
                        )
                    """);
        }
    }

    public synchronized long createPost(
            UUID townId,
            UUID authorId,
            String title,
            String description,
            PostCategory category
    ) throws SQLException {

        long now = System.currentTimeMillis();

        String sql = """
                    INSERT INTO town_board_posts (
                        town_id, author_id, title, description,
                        category, status, created_at, updated_at
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, townId.toString());
            statement.setString(2, authorId.toString());
            statement.setString(3, title);
            statement.setString(4, description);
            statement.setString(5, category.name());
            statement.setString(6, PostStatus.OPEN.name());
            statement.setLong(7, now);
            statement.setLong(8, now);

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException("Failed to create town board post.");
    }

    public synchronized List<TownBoardPost> getPosts(UUID townId)
            throws SQLException {

        List<TownBoardPost> posts = new ArrayList<>();

        String sql = """
                    SELECT * FROM town_board_posts
                    WHERE town_id = ?
                    ORDER BY created_at DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, townId.toString());

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    posts.add(readPost(results));
                }
            }
        }

        return posts;
    }

    public synchronized Optional<TownBoardPost> getPost(long postId)
            throws SQLException {

        String sql = """
                    SELECT * FROM town_board_posts
                    WHERE id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, postId);

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return Optional.of(readPost(results));
                }
            }
        }

        return Optional.empty();
    }

    public synchronized boolean updateStatus(long postId, PostStatus status)
            throws SQLException {

        String sql = """
                    UPDATE town_board_posts
                    SET status = ?, updated_at = ?
                    WHERE id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, System.currentTimeMillis());
            statement.setLong(3, postId);

            return statement.executeUpdate() > 0;
        }
    }

    public synchronized boolean deletePost(long postId)
            throws SQLException {

        String sql = "DELETE FROM town_board_posts WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, postId);
            return statement.executeUpdate() > 0;
        }
    }

    private TownBoardPost readPost(ResultSet results)
            throws SQLException {

        return new TownBoardPost(
                results.getLong("id"),
                UUID.fromString(results.getString("town_id")),
                UUID.fromString(results.getString("author_id")),
                results.getString("title"),
                results.getString("description"),
                PostCategory.valueOf(results.getString("category")),
                PostStatus.valueOf(results.getString("status")),
                results.getLong("created_at"),
                results.getLong("updated_at")
        );
    }

    public synchronized long createReply(
            long postId,
            UUID authorId,
            String content
    ) throws SQLException {

        // Make sure the post exists.
        if (getPost(postId).isEmpty()) {
            throw new SQLException("Post does not exist.");
        }

        String sql = """
                    INSERT INTO town_board_replies (
                        post_id, author_id, content, created_at
                    )
                    VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setLong(1, postId);
            statement.setString(2, authorId.toString());
            statement.setString(3, content);
            statement.setLong(4, System.currentTimeMillis());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException("Failed to create reply.");
    }

    public synchronized List<TownBoardReply> getReplies(long postId)
            throws SQLException {

        List<TownBoardReply> replies = new ArrayList<>();

        String sql = """
                    SELECT * FROM town_board_replies
                    WHERE post_id = ?
                    ORDER BY created_at ASC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, postId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    replies.add(new TownBoardReply(
                            results.getLong("id"),
                            results.getLong("post_id"),
                            UUID.fromString(results.getString("author_id")),
                            results.getString("content"),
                            results.getLong("created_at")
                    ));
                }
            }
        }

        return replies;
    }

    public synchronized void close() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}