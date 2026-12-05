package data_access;

import org.sqlite.SQLiteConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Owns the SQLite file: opens connections, creates the schema and runs transactions.
 * Holds no queries about clothing or outfits; those live in SqliteRepository.
 */
public final class SqliteDatabase {
    private static final int SCHEMA_VERSION = 2;   // 2: added clothing_tag

    private static final String[] SCHEMA = {
            "CREATE TABLE IF NOT EXISTS metadata ("
                    + "key TEXT PRIMARY KEY, value TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS clothing ("
                    + "id TEXT PRIMARY KEY, name TEXT NOT NULL, "
                    + "type TEXT NOT NULL CHECK (type IN ('HAT', 'TOP', 'BOTTOM', 'SHOES')), "
                    + "image_path TEXT NOT NULL, embedding BLOB NOT NULL)",
            "CREATE TABLE IF NOT EXISTS clothing_feature ("
                    + "clothing_id TEXT NOT NULL REFERENCES clothing(id) ON DELETE CASCADE, "
                    + "position INTEGER NOT NULL, feature TEXT NOT NULL, "
                    + "PRIMARY KEY (clothing_id, position))",
            "CREATE TABLE IF NOT EXISTS outfit ("
                    + "id TEXT PRIMARY KEY, name TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS tag ("
                    + "id TEXT PRIMARY KEY, name TEXT NOT NULL UNIQUE COLLATE NOCASE)",
            // Added in schema 2. IF NOT EXISTS means older files get it the next time they open.
            "CREATE TABLE IF NOT EXISTS clothing_tag ("
                    + "clothing_id TEXT NOT NULL REFERENCES clothing(id) ON DELETE CASCADE, "
                    + "tag_id TEXT NOT NULL REFERENCES tag(id) ON DELETE CASCADE, "
                    + "position INTEGER NOT NULL, PRIMARY KEY (clothing_id, tag_id))",
            "CREATE TABLE IF NOT EXISTS outfit_clothing ("
                    + "outfit_id TEXT NOT NULL REFERENCES outfit(id) ON DELETE CASCADE, "
                    + "clothing_id TEXT NOT NULL REFERENCES clothing(id) ON DELETE CASCADE, "
                    + "position INTEGER NOT NULL, PRIMARY KEY (outfit_id, clothing_id))",
            "CREATE INDEX IF NOT EXISTS outfit_clothing_by_clothing ON outfit_clothing(clothing_id)",
            "CREATE TABLE IF NOT EXISTS outfit_tag ("
                    + "outfit_id TEXT NOT NULL REFERENCES outfit(id) ON DELETE CASCADE, "
                    + "tag_id TEXT NOT NULL REFERENCES tag(id) ON DELETE CASCADE, "
                    + "position INTEGER NOT NULL, PRIMARY KEY (outfit_id, tag_id))"
    };

    /** A unit of database work that may throw SQLException. */
    @FunctionalInterface
    public interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private final String url;
    private final SQLiteConfig config = new SQLiteConfig();

    /**
     * @param file             database file, created if missing (with its folders)
     * @param embeddingModelId id of the model that makes the vectors, e.g. "fashion-clip-int8".
     *                         Vectors from different models can't be compared, so opening a
     *                         database made with another model fails loudly.
     */
    public SqliteDatabase(Path file, String embeddingModelId) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        this.url = "jdbc:sqlite:" + file.toAbsolutePath();
        config.enforceForeignKeys(true);   // SQLite ignores REFERENCES unless this is on
        config.setBusyTimeout(5000);       // wait instead of failing if another thread writes
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        initialize(embeddingModelId);
    }

    /** Runs read-only work on a fresh connection. */
    public <T> T read(SqlWork<T> work) {
        try (Connection connection = connect()) {
            return work.run(connection);
        } catch (SQLException ex) {
            throw new IllegalStateException("Database read failed.", ex);
        }
    }

    /** Runs work in one transaction: either everything is saved, or nothing is. */
    public <T> T write(SqlWork<T> work) {
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Database write failed.", ex);
        }
    }

    private Connection connect() throws SQLException {
        return config.createConnection(url);
    }

    private void initialize(String embeddingModelId) {
        write(connection -> {
            try (Statement statement = connection.createStatement()) {
                for (String sql : SCHEMA) statement.execute(sql);
                statement.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            }
            String storedModel = readMetadata(connection, "embedding_model");
            if (storedModel == null) {
                writeMetadata(connection, "embedding_model", embeddingModelId);
            } else if (!storedModel.equals(embeddingModelId)) {
                throw new IllegalStateException("This database stores vectors from model \""
                        + storedModel + "\", but the app now uses \"" + embeddingModelId
                        + "\". Re-embed the wardrobe or delete the database file.");
            }
            return null;
        });
    }

    private static String readMetadata(Connection connection, String key) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT value FROM metadata WHERE key = ?")) {
            select.setString(1, key);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private static void writeMetadata(Connection connection, String key, String value)
            throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO metadata (key, value) VALUES (?, ?)")) {
            insert.setString(1, key);
            insert.setString(2, value);
            insert.executeUpdate();
        }
    }
}
