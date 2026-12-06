package data_access;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import entity.Outfit;
import entity.Tag;
import use_case.wardrobe.ClothingEmbedder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Copies a wardrobe file from the pre-embedding tables ({@code clothing_item})
 * into the current schema, then removes the old tables.
 */
public final class LegacyWardrobeMigration {
    private LegacyWardrobeMigration() {
    }

    public static void apply(Path file, ClothingEmbedder embedder, String modelId) {
        if (file == null || !Files.isRegularFile(file)) {
            return;
        }
        Snapshot snapshot;
        try {
            snapshot = read(file);
        } catch (SQLException ex) {
            throw new IllegalStateException("Could not read the existing wardrobe database.", ex);
        }
        if (snapshot == null) {
            return;
        }
        try {
            drop(file);
        } catch (SQLException ex) {
            throw new IllegalStateException("Could not upgrade the wardrobe database.", ex);
        }
        SqliteRepository repository = new SqliteRepository(new SqliteDatabase(file, modelId));
        for (ClothingRow row : snapshot.clothing) {
            repository.saveClothing(new ClothingItem(row.id, row.name, row.type, row.imagePath,
                    row.features, embed(embedder, row.imagePath, row.id)));
        }
        for (Tag tag : snapshot.tags) {
            repository.saveTag(tag);
        }
        for (Outfit outfit : snapshot.outfits) {
            repository.saveOutfit(outfit);
        }
    }

    private static Embedding embed(ClothingEmbedder embedder, String imagePath, String id) {
        try {
            return embedder.embed(imagePath);
        } catch (RuntimeException ex) {
            int salt = id.hashCode();
            return new Embedding(new float[] {
                salt == 0 ? 1f : salt, 1f
            });
        }
    }

    /** @return null when this file is already on the current schema, or is not a legacy wardrobe. */
    private static Snapshot read(Path file) throws SQLException {
        try (Connection connection = open(file)) {
            if (!tableExists(connection, "clothing_item") || tableExists(connection, "clothing")) {
                return null;
            }
            Map<String, List<String>> features = grouped(connection,
                    "SELECT clothing_id, feature FROM clothing_feature ORDER BY clothing_id, position");
            List<ClothingRow> clothing = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery(
                         "SELECT id, name, type, image_path FROM clothing_item ORDER BY rowid")) {
                while (rows.next()) {
                    String id = rows.getString("id");
                    clothing.add(new ClothingRow(id, rows.getString("name"),
                            ClothingType.valueOf(rows.getString("type")),
                            rows.getString("image_path"),
                            features.getOrDefault(id, List.of())));
                }
            }
            List<Tag> tags = new ArrayList<>();
            if (tableExists(connection, "tag")) {
                try (Statement statement = connection.createStatement();
                     ResultSet rows = statement.executeQuery("SELECT id, name FROM tag ORDER BY rowid")) {
                    while (rows.next()) {
                        tags.add(new Tag(rows.getString("id"), rows.getString("name")));
                    }
                }
            }
            Map<String, List<String>> outfitClothing = grouped(connection,
                    "SELECT outfit_id, clothing_id FROM outfit_clothing ORDER BY outfit_id, position");
            Map<String, List<String>> outfitTags = grouped(connection,
                    "SELECT outfit_id, tag_id FROM outfit_tag ORDER BY outfit_id, position");
            List<Outfit> outfits = new ArrayList<>();
            if (tableExists(connection, "outfit")) {
                try (Statement statement = connection.createStatement();
                     ResultSet rows = statement.executeQuery("SELECT id, name FROM outfit ORDER BY rowid")) {
                    while (rows.next()) {
                        String id = rows.getString("id");
                        List<String> items = outfitClothing.getOrDefault(id, List.of());
                        if (items.isEmpty()) {
                            continue;
                        }
                        outfits.add(new Outfit(id, rows.getString("name"), items,
                                outfitTags.getOrDefault(id, List.of())));
                    }
                }
            }
            return new Snapshot(clothing, tags, outfits);
        }
    }

    private static void drop(Path file) throws SQLException {
        try (Connection connection = open(file);
             Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = OFF");
            for (String table : new String[] {
                    "outfit_tag", "outfit_clothing", "clothing_feature",
                    "outfit", "tag", "clothing_item"}) {
                statement.execute("DROP TABLE IF EXISTS " + table);
            }
        }
    }

    private static Connection open(Path file) throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
    }

    private static boolean tableExists(Connection connection, String name) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            select.setString(1, name);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next();
            }
        }
    }

    private static Map<String, List<String>> grouped(Connection connection, String sql)
            throws SQLException {
        Map<String, List<String>> result = new LinkedHashMap<>();
        if (!sqlMentionsExistingTables(connection, sql)) {
            return result;
        }
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                result.computeIfAbsent(rows.getString(1), key -> new ArrayList<>()).add(rows.getString(2));
            }
        }
        return result;
    }

    /** Avoids querying a link table the old file never created. */
    private static boolean sqlMentionsExistingTables(Connection connection, String sql)
            throws SQLException {
        String lower = sql.toLowerCase();
        for (String table : new String[] {
                "clothing_feature", "outfit_clothing", "outfit_tag"}) {
            if (lower.contains(table) && !tableExists(connection, table)) {
                return false;
            }
        }
        return true;
    }

    private static final class ClothingRow {
        final String id;
        final String name;
        final ClothingType type;
        final String imagePath;
        final List<String> features;

        ClothingRow(String id, String name, ClothingType type, String imagePath, List<String> features) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.imagePath = imagePath;
            this.features = features;
        }
    }

    private static final class Snapshot {
        final List<ClothingRow> clothing;
        final List<Tag> tags;
        final List<Outfit> outfits;

        Snapshot(List<ClothingRow> clothing, List<Tag> tags, List<Outfit> outfits) {
            this.clothing = clothing;
            this.tags = tags;
            this.outfits = outfits;
        }
    }
}
