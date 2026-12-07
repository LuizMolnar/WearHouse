package data_access;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import entity.Outfit;
import entity.Tag;
import use_case.wardrobe.WardrobeRepository;
import use_case.suggest_clothing.SuggestionDataAccess;
import use_case.check_clothing_usage.ClothingUsageDataAccess;
import use_case.outfit.OutfitRepository;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite implementation of the wardrobe and outfit ports.
 * Every write runs in a single transaction, so a failure never leaves half-saved data.
 * Rows come back in the order they were first saved (SQLite rowid).
 */
public final class SqliteRepository implements WardrobeRepository, OutfitRepository,
        SuggestionDataAccess, ClothingUsageDataAccess {
    private final SqliteDatabase database;

    public SqliteRepository(SqliteDatabase database) {
        this.database = database;
    }

    // ---------- clothing ----------

    @Override public List<ClothingItem> getClothing() {
        return database.read(connection -> {
            Map<String, List<String>> features = grouped(connection,
                    "SELECT clothing_id, feature FROM clothing_feature ORDER BY clothing_id, position");
            Map<String, List<String>> tags = grouped(connection,
                    "SELECT clothing_id, tag_id FROM clothing_tag ORDER BY clothing_id, position");
            List<ClothingItem> items = new ArrayList<>();
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT id, name, type, image_path, embedding FROM clothing ORDER BY rowid");
                 ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String id = rows.getString("id");
                    items.add(new ClothingItem(id, rows.getString("name"),
                            ClothingType.valueOf(rows.getString("type")),
                            rows.getString("image_path"),
                            features.getOrDefault(id, List.of()),
                            decode(rows.getBytes("embedding")),
                            tags.getOrDefault(id, List.of())));
                }
            }
            return items;
        });
    }

    @Override public void saveClothing(ClothingItem item) {
        database.write(connection -> {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO clothing (id, name, type, image_path, embedding) "
                            + "VALUES (?, ?, ?, ?, ?)")) {
                insert.setString(1, item.getId());
                insert.setString(2, item.getName());
                insert.setString(3, item.getType().name());
                insert.setString(4, item.getImagePath());
                insert.setBytes(5, encode(item.getEmbedding()));
                insert.executeUpdate();
            }
            insertFeatures(connection, item);
            insertClothingTags(connection, item);
            return null;
        });
    }

    @Override public void updateClothing(ClothingItem item) {
        database.write(connection -> {
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE clothing SET name = ?, type = ?, image_path = ?, embedding = ? "
                            + "WHERE id = ?")) {
                update.setString(1, item.getName());
                update.setString(2, item.getType().name());
                update.setString(3, item.getImagePath());
                update.setBytes(4, encode(item.getEmbedding()));
                update.setString(5, item.getId());
                if (update.executeUpdate() == 0) {
                    throw new IllegalStateException("No clothing item with id " + item.getId());
                }
            }
            execute(connection, "DELETE FROM clothing_feature WHERE clothing_id = ?", item.getId());
            execute(connection, "DELETE FROM clothing_tag WHERE clothing_id = ?", item.getId());
            insertFeatures(connection, item);
            insertClothingTags(connection, item);
            return null;
        });
    }

    @Override public void deleteClothing(String clothingId) {
        database.write(connection -> {
            try (PreparedStatement exists = connection.prepareStatement(
                    "SELECT 1 FROM clothing WHERE id = ?")) {
                exists.setString(1, clothingId);
                try (ResultSet rows = exists.executeQuery()) {
                    if (!rows.next()) {
                        throw new IllegalArgumentException("This clothing item no longer exists.");
                    }
                }
            }
            // ON DELETE CASCADE also removes its features, tag links and rows in outfit_clothing.
            execute(connection, "DELETE FROM clothing WHERE id = ?", clothingId);
            // An Outfit needs at least one item, so drop outfits that are now empty.
            try (PreparedStatement deleteEmpty = connection.prepareStatement(
                    "DELETE FROM outfit WHERE id NOT IN (SELECT outfit_id FROM outfit_clothing)")) {
                deleteEmpty.executeUpdate();
            }
            return null;
        });
    }

    // ---------- outfits ----------

    @Override public List<Outfit> getOutfits() {
        return database.read(connection -> {
            Map<String, List<String>> clothing = grouped(connection,
                    "SELECT outfit_id, clothing_id FROM outfit_clothing ORDER BY outfit_id, position");
            Map<String, List<String>> tags = grouped(connection,
                    "SELECT outfit_id, tag_id FROM outfit_tag ORDER BY outfit_id, position");
            List<Outfit> outfits = new ArrayList<>();
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT id, name FROM outfit ORDER BY rowid");
                 ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String id = rows.getString("id");
                    outfits.add(new Outfit(id, rows.getString("name"),
                            clothing.getOrDefault(id, List.of()),
                            tags.getOrDefault(id, List.of())));
                }
            }
            return outfits;
        });
    }

    /** Creates the outfit, or replaces name, clothing and tags of the one with the same id. */
    @Override public void saveOutfit(Outfit outfit) {
        database.write(connection -> {
            try (PreparedStatement upsert = connection.prepareStatement(
                    "INSERT INTO outfit (id, name) VALUES (?, ?) "
                            + "ON CONFLICT(id) DO UPDATE SET name = excluded.name")) {
                upsert.setString(1, outfit.getId());
                upsert.setString(2, outfit.getName());
                upsert.executeUpdate();
            }
            execute(connection, "DELETE FROM outfit_clothing WHERE outfit_id = ?", outfit.getId());
            execute(connection, "DELETE FROM outfit_tag WHERE outfit_id = ?", outfit.getId());
            insertOrdered(connection,
                    "INSERT INTO outfit_clothing (outfit_id, clothing_id, position) VALUES (?, ?, ?)",
                    outfit.getId(), outfit.getClothingIds());
            insertOrdered(connection,
                    "INSERT INTO outfit_tag (outfit_id, tag_id, position) VALUES (?, ?, ?)",
                    outfit.getId(), outfit.getTagIds());
            return null;
        });
    }

    @Override public void deleteOutfit(String outfitId) {
        database.write(connection -> {
            execute(connection, "DELETE FROM outfit WHERE id = ?", outfitId);
            return null;
        });
    }

    // ---------- tags ----------

    @Override public List<Tag> getTags() {
        return database.read(connection -> {
            List<Tag> tags = new ArrayList<>();
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT id, name FROM tag ORDER BY rowid");
                 ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    tags.add(new Tag(rows.getString("id"), rows.getString("name")));
                }
            }
            return tags;
        });
    }

    @Override public void saveTag(Tag tag) {
        database.write(connection -> {
            try (PreparedStatement upsert = connection.prepareStatement(
                    "INSERT INTO tag (id, name) VALUES (?, ?) "
                            + "ON CONFLICT(id) DO UPDATE SET name = excluded.name")) {
                upsert.setString(1, tag.getId());
                upsert.setString(2, tag.getName());
                upsert.executeUpdate();
            }
            return null;
        });
    }

    // ---------- helpers ----------

    private static void insertFeatures(Connection connection, ClothingItem item)
            throws SQLException {
        insertOrdered(connection,
                "INSERT INTO clothing_feature (clothing_id, feature, position) VALUES (?, ?, ?)",
                item.getId(), item.getExtractedFeatures());
    }

    private static void insertClothingTags(Connection connection, ClothingItem item)
            throws SQLException {
        insertOrdered(connection,
                "INSERT INTO clothing_tag (clothing_id, tag_id, position) VALUES (?, ?, ?)",
                item.getId(), item.getTagIds());
    }

    /** Inserts (owner, value, position) rows in one batch, keeping the list order. */
    private static void insertOrdered(Connection connection, String sql, String ownerId,
                                      List<String> values) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.size(); i++) {
                insert.setString(1, ownerId);
                insert.setString(2, values.get(i));
                insert.setInt(3, i);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    /** Runs a query returning (owner, value) pairs and groups the values by owner. */
    private static Map<String, List<String>> grouped(Connection connection, String sql)
            throws SQLException {
        Map<String, List<String>> result = new LinkedHashMap<>();
        try (PreparedStatement select = connection.prepareStatement(sql);
             ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                result.computeIfAbsent(rows.getString(1), k -> new ArrayList<>())
                        .add(rows.getString(2));
            }
        }
        return result;
    }

    private static void execute(Connection connection, String sql, String parameter)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, parameter);
            statement.executeUpdate();
        }
    }

    /** float[] -> bytes, 4 per value, little-endian. 512 floats = 2 KB. */
    private static byte[] encode(Embedding embedding) {
        float[] values = embedding.toArray();
        ByteBuffer buffer = ByteBuffer.allocate(values.length * Float.BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);
        buffer.asFloatBuffer().put(values);
        return buffer.array();
    }

    private static Embedding decode(byte[] bytes) {
        float[] values = new float[bytes.length / Float.BYTES];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(values);
        return new Embedding(values);
    }
}
