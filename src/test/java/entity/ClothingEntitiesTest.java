package entity;

import org.junit.jupiter.api.Test;
import use_case.wardrobe.WardrobeOutputData;
import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClothingEntitiesTest {
    private static final Embedding EMBEDDING = new Embedding(new float[] {1f, 2f});

    @Test
    void clothingItemWithTagsExposesAllFields() {
        ClothingItem item = new ClothingItem("id", "Cap", ClothingType.HAT, "cap.png",
                List.of("blue"), EMBEDDING, List.of("t1", "t2"));

        assertEquals("id", item.getId());
        assertEquals("Cap", item.getName());
        assertEquals(ClothingType.HAT, item.getType());
        assertEquals("cap.png", item.getImagePath());
        assertEquals(List.of("blue"), item.getExtractedFeatures());
        assertSame(EMBEDDING, item.getEmbedding());
        assertEquals(List.of("t1", "t2"), item.getTagIds());
    }

    @Test
    void clothingItemWithoutTagsDefaultsToNoTags() {
        ClothingItem item = new ClothingItem("id", "Cap", ClothingType.HAT, "cap.png",
                List.of(), EMBEDDING);

        assertTrue(item.getTagIds().isEmpty());
        assertSame(EMBEDDING, item.getEmbedding());
    }

    @Test
    void clothingItemCopiesItsTagList() {
        java.util.List<String> tags = new java.util.ArrayList<>(List.of("t1"));
        ClothingItem item = new ClothingItem("id", "Cap", ClothingType.HAT, "", List.of(),
                EMBEDDING, tags);

        tags.add("t2");

        assertEquals(List.of("t1"), item.getTagIds());
        assertThrows(UnsupportedOperationException.class, () -> item.getTagIds().add("t3"));
    }

    @Test
    void clothingItemRequiresNonNullFields() {
        assertThrows(NullPointerException.class,
                () -> new ClothingItem(null, "Cap", ClothingType.HAT, "", List.of(), EMBEDDING));
        assertThrows(NullPointerException.class,
                () -> new ClothingItem("id", "Cap", ClothingType.HAT, "", List.of(), null));
    }

    @Test
    void tagTrimsItsNameAndRejectsBlank() {
        assertEquals("Summer", new Tag("t1", "  Summer ").getName());
        assertEquals("t1", new Tag("t1", "Summer").getId());
        assertThrows(IllegalArgumentException.class, () -> new Tag("t1", " "));
        assertThrows(IllegalArgumentException.class, () -> new Tag("t1", null));
    }

    @Test
    void clothingDataDefaultsToNoTags() {
        ClothingData data = new ClothingData("id", "Cap", "HAT", "cap.png");

        assertEquals("id", data.id);
        assertEquals("Cap", data.name);
        assertEquals("HAT", data.category);
        assertEquals("cap.png", data.imagePath);
        assertTrue(data.tagIds.isEmpty());
    }

    @Test
    void clothingDataKeepsGivenTags() {
        assertEquals(List.of("t1"), new ClothingData("id", "Cap", "HAT", "", List.of("t1")).tagIds);
    }

    @Test
    void wardrobeOutputDataIsImmutableSnapshot() {
        WardrobeOutputData data = new WardrobeOutputData(
                List.of(new ClothingData("id", "Cap", "HAT", "")),
                List.of(new TagData("t1", "Summer")), 3, "msg", true, false);

        assertEquals("msg", data.message);
        assertEquals(3, data.totalClothing);
        assertTrue(data.itemAdded);
        assertEquals(1, data.clothing.size());
        assertEquals("Summer", data.tags.get(0).name);
        assertThrows(UnsupportedOperationException.class, () -> data.clothing.clear());
        assertThrows(UnsupportedOperationException.class, () -> data.tags.clear());
    }
}
