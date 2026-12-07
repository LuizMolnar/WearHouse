package use_case.wardrobe;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import entity.Tag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.outfit.OutfitOutputData.ClothingData;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WardrobeInteractorTest {
    private FakeRepository repository;
    private static final Embedding EXISTING_EMBEDDING = new Embedding(new float[] {1f, 2f, 3f});

    private FakeImageStore imageStore;
    private FakeEmbedder embedder;
    private CapturingOutput output;
    private WardrobeInteractor interactor;

    @BeforeEach
    void setUp() {
        repository = new FakeRepository();
        repository.items.add(new ClothingItem("top-1", "White T-shirt", ClothingType.TOP,
                "/images/top.png", List.of("white"), EXISTING_EMBEDDING, List.of()));
        repository.tags.add(new Tag("t1", "Summer"));
        imageStore = new FakeImageStore();
        embedder = new FakeEmbedder();
        output = new CapturingOutput();
        interactor = new WardrobeInteractor(repository, new FakeBackgroundRemover(), imageStore, embedder, output);
    }

    private void assertError(String message) {
        assertEquals(message, output.error);
        assertNull(output.last);
    }

    // ---- load ----

    @Test
    void loadPublishesWardrobeAndTags() {
        interactor.load();

        assertNull(output.error);
        assertEquals("", output.last.message);
        assertFalse(output.last.itemAdded);
        assertFalse(output.last.itemUpdated);
        assertEquals(1, output.last.clothing.size());
        ClothingData shown = output.last.clothing.get(0);
        assertEquals("top-1", shown.id);
        assertEquals("White T-shirt", shown.name);
        assertEquals("TOP", shown.category);
        assertEquals("/images/top.png", shown.imagePath);
        assertTrue(shown.tagIds.isEmpty());
        assertEquals(1, output.last.tags.size());
        assertEquals("t1", output.last.tags.get(0).id);
        assertEquals("Summer", output.last.tags.get(0).name);
    }

    @Test
    void unexpectedFailureIsReportedAsGenericError() {
        repository.readFailure = new IllegalStateException("db down");

        interactor.load();

        assertError("Could not complete the operation. Please retry.");
    }

    // ---- addClothing ----

    @Test
    void addClothingSavesTrimmedItemWithDeduplicatedTags() {
        interactor.addClothing("  Cap  ", "HAT", "cap.png", List.of("t1", "t1"));

        assertNull(output.error);
        assertTrue(output.last.itemAdded);
        assertFalse(output.last.itemUpdated);
        assertEquals("Added \"Cap\" to your wardrobe.", output.last.message);
        assertEquals(2, output.last.clothing.size());
        ClothingData added = output.last.clothing.get(1);
        assertEquals("Cap", added.name);
        assertEquals("HAT", added.category);
        assertEquals("stored/cap.png", added.imagePath);
        assertEquals(List.of("t1"), added.tagIds);
        assertEquals(List.of("cap.png"), imageStore.stored);
        assertEquals(2, repository.items.size());
        assertTrue(repository.items.get(1).getExtractedFeatures().isEmpty());
        assertEquals(List.of("t1"), repository.items.get(1).getTagIds());
    }

    @Test
    void addClothingEmbedsTheStoredCopyOfTheImage() {
        interactor.addClothing("Cap", "HAT", "cap.png", List.of());

        assertEquals(List.of("stored/cap.png"), embedder.embedded);
        assertEquals(FakeEmbedder.embeddingFor("stored/cap.png"),
                repository.items.get(1).getEmbedding());
    }

    @Test
    void addClothingReportsImageThatCannotBeEmbedded() {
        interactor.addClothing("Cap", "HAT", "unembeddable.png", List.of());

        assertError("The image could not be read. Please choose another image.");
        assertEquals(1, repository.items.size());
    }

    @Test
    void addClothingTreatsNullTagListAsNoTags() {
        interactor.addClothing("Cap", "HAT", "cap.png", null);

        assertNull(output.error);
        assertTrue(output.last.clothing.get(1).tagIds.isEmpty());
    }

    @Test
    void addClothingRejectsMissingName() {
        interactor.addClothing(null, "HAT", "cap.png", List.of());
        assertError("Enter a name for the clothing item.");

        output.reset();
        interactor.addClothing("   ", "HAT", "cap.png", List.of());
        assertError("Enter a name for the clothing item.");
        assertEquals(1, repository.items.size());
        assertTrue(imageStore.stored.isEmpty());
    }

    @Test
    void addClothingRejectsMissingType() {
        interactor.addClothing("Cap", null, "cap.png", List.of());
        assertError("Select a clothing type.");

        output.reset();
        interactor.addClothing("Cap", "  ", "cap.png", List.of());
        assertError("Select a clothing type.");
        assertEquals(1, repository.items.size());
    }

    @Test
    void addClothingRejectsInvalidType() {
        interactor.addClothing("Cap", "COAT", "cap.png", List.of());

        assertError("Select a valid clothing type.");
    }

    @Test
    void addClothingRejectsMissingImage() {
        interactor.addClothing("Cap", "HAT", null, List.of());
        assertError("Select an image of the clothing item.");

        output.reset();
        interactor.addClothing("Cap", "HAT", "", List.of());
        assertError("Select an image of the clothing item.");
        assertEquals(1, repository.items.size());
    }

    @Test
    void addClothingRejectsUnknownTagWithoutStoringImage() {
        interactor.addClothing("Cap", "HAT", "cap.png", List.of("missing"));

        assertError("A selected tag no longer exists. Reload and try again.");
        assertTrue(imageStore.stored.isEmpty());
        assertEquals(1, repository.items.size());
    }

    @Test
    void addClothingReportsUnreadableImage() {
        interactor.addClothing("Cap", "HAT", "bad", List.of());

        assertError("The image could not be read. Please choose another image.");
        assertEquals(1, repository.items.size());
    }

    @Test
    void addClothingReportsSaveFailure() {
        repository.saveFailure = new IllegalStateException("disk full");

        interactor.addClothing("Cap", "HAT", "cap.png", List.of());

        assertError("Could not complete the operation. Please retry.");
        assertEquals(1, repository.items.size());
    }

    // ---- editClothing ----

    @Test
    void editClothingKeepsImageWhenNoneGiven() {
        interactor.editClothing("top-1", "  Shirt ", "BOTTOM", null, List.of("t1"));

        assertNull(output.error);
        assertTrue(output.last.itemUpdated);
        assertFalse(output.last.itemAdded);
        assertEquals("Updated \"Shirt\".", output.last.message);
        ClothingData updated = output.last.clothing.get(0);
        assertEquals("top-1", updated.id);
        assertEquals("Shirt", updated.name);
        assertEquals("BOTTOM", updated.category);
        assertEquals("/images/top.png", updated.imagePath);
        assertEquals(List.of("t1"), updated.tagIds);
        assertEquals(List.of("white"), repository.items.get(0).getExtractedFeatures());
        assertEquals(List.of("t1"), repository.items.get(0).getTagIds());
        assertEquals(EXISTING_EMBEDDING, repository.items.get(0).getEmbedding());
        assertTrue(imageStore.stored.isEmpty());
        assertTrue(embedder.embedded.isEmpty());
    }

    @Test
    void editClothingKeepsImageWhenBlankPathGiven() {
        interactor.editClothing("top-1", "Shirt", "TOP", "  ", null);

        assertNull(output.error);
        assertEquals("/images/top.png", output.last.clothing.get(0).imagePath);
        assertTrue(output.last.clothing.get(0).tagIds.isEmpty());
        assertTrue(imageStore.stored.isEmpty());
    }

    @Test
    void editClothingReplacesImageWhenNewOneGiven() {
        interactor.editClothing("top-1", "Shirt", "TOP", "new.png", List.of());

        assertNull(output.error);
        assertEquals("stored/new.png", output.last.clothing.get(0).imagePath);
        assertEquals(List.of("new.png"), imageStore.stored);
        assertEquals(List.of("stored/new.png"), embedder.embedded);
        assertEquals(FakeEmbedder.embeddingFor("stored/new.png"),
                repository.items.get(0).getEmbedding());
    }

    @Test
    void editClothingKeepsOriginalWhenNewImageCannotBeEmbedded() {
        interactor.editClothing("top-1", "Shirt", "TOP", "unembeddable.png", List.of());

        assertError("The image could not be read. Please choose another image.");
        assertEquals("White T-shirt", repository.items.get(0).getName());
        assertEquals(EXISTING_EMBEDDING, repository.items.get(0).getEmbedding());
    }

    @Test
    void editClothingRejectsInvalidInput() {
        interactor.editClothing("top-1", " ", "TOP", null, List.of());
        assertError("Enter a name for the clothing item.");

        output.reset();
        interactor.editClothing("top-1", "Shirt", "COAT", null, List.of());
        assertError("Select a valid clothing type.");

        output.reset();
        interactor.editClothing("top-1", "Shirt", "TOP", null, List.of("missing"));
        assertError("A selected tag no longer exists. Reload and try again.");
        assertEquals("White T-shirt", repository.items.get(0).getName());
    }

    @Test
    void editClothingRejectsUnknownItem() {
        interactor.editClothing("nope", "Shirt", "TOP", null, List.of());

        assertError("This clothing item no longer exists. Refresh and try again.");
    }

    @Test
    void editClothingKeepsOriginalWhenNewImageIsUnreadable() {
        interactor.editClothing("top-1", "Shirt", "TOP", "bad", List.of());

        assertError("The image could not be read. Please choose another image.");
        assertEquals("White T-shirt", repository.items.get(0).getName());
        assertEquals("/images/top.png", repository.items.get(0).getImagePath());
    }

    // ---- deleteClothing ----

    @Test
    void deleteClothingRemovesItem() {
        interactor.deleteClothing("top-1");

        assertNull(output.error);
        assertTrue(output.last.itemUpdated);
        assertEquals("Deleted \"White T-shirt\" from your wardrobe.", output.last.message);
        assertTrue(output.last.clothing.isEmpty());
        assertTrue(repository.items.isEmpty());
    }

    @Test
    void deleteClothingRejectsUnknownItem() {
        interactor.deleteClothing("nope");

        assertError("This clothing item no longer exists. Refresh and try again.");
        assertEquals(1, repository.items.size());
    }

    // ---- image cleanup ----

    @Test
    void addClothingKeepsTheImageOfTheSavedItem() {
        interactor.addClothing("Cap", "HAT", "cap.png", List.of());

        assertNull(output.error);
        assertTrue(imageStore.deleted.isEmpty());
    }

    @Test
    void addClothingDeletesTheStoredImageWhenEmbeddingFails() {
        interactor.addClothing("Cap", "HAT", "unembeddable.png", List.of());

        assertEquals(List.of("stored/unembeddable.png"), imageStore.deleted);
    }

    @Test
    void addClothingDeletesTheStoredImageWhenSaveFails() {
        repository.saveFailure = new IllegalStateException("disk full");

        interactor.addClothing("Cap", "HAT", "cap.png", List.of());

        assertEquals(List.of("stored/cap.png"), imageStore.deleted);
    }

    @Test
    void editClothingDeletesTheReplacedImage() {
        interactor.editClothing("top-1", "Shirt", "TOP", "new.png", List.of());

        assertNull(output.error);
        assertEquals(List.of("/images/top.png"), imageStore.deleted);
    }

    @Test
    void editClothingDeletesTheNewImageWhenTheEditFails() {
        interactor.editClothing("top-1", "Shirt", "TOP", "unembeddable.png", List.of());
        assertEquals(List.of("stored/unembeddable.png"), imageStore.deleted);

        imageStore.deleted.clear();
        repository.updateFailure = new IllegalStateException("disk full");
        interactor.editClothing("top-1", "Shirt", "TOP", "new.png", List.of());
        assertEquals(List.of("stored/new.png"), imageStore.deleted);
        assertEquals("/images/top.png", repository.items.get(0).getImagePath());
    }

    @Test
    void editClothingWithoutNewImageDeletesNothing() {
        interactor.editClothing("top-1", "Shirt", "TOP", null, List.of());
        repository.updateFailure = new IllegalStateException("disk full");
        interactor.editClothing("top-1", "Shirt", "TOP", null, List.of());

        assertTrue(imageStore.deleted.isEmpty());
    }

    @Test
    void deleteClothingDeletesItsImage() {
        interactor.deleteClothing("top-1");

        assertEquals(List.of("/images/top.png"), imageStore.deleted);
    }

    @Test
    void failedDeleteKeepsTheImage() {
        repository.deleteFailure = new IllegalStateException("disk full");

        interactor.deleteClothing("top-1");

        assertError("Could not complete the operation. Please retry.");
        assertTrue(imageStore.deleted.isEmpty());
    }

    // ---- createTag ----

    @Test
    void createTagSavesAndPublishes() {
        interactor.createTag("Winter");

        assertNull(output.error);
        assertEquals("Tag created. Select it to add it to your clothing.", output.last.message);
        assertFalse(output.last.itemAdded);
        assertFalse(output.last.itemUpdated);
        assertEquals(2, output.last.tags.size());
        assertEquals("Winter", output.last.tags.get(1).name);
        assertNotNull(output.last.tags.get(1).id);
    }

    @Test
    void createTagRejectsDuplicateNameIgnoringCase() {
        interactor.createTag("summer");

        assertError("A tag with this name already exists.");
        assertEquals(1, repository.tags.size());
    }

    @Test
    void createTagRejectsBlankName() {
        interactor.createTag("   ");

        assertError("Enter a tag name.");
        assertEquals(1, repository.tags.size());
    }

    // ---- test doubles ----

    // ---- filter ----

    private void addFilterItems() {
        repository.items.add(new ClothingItem("hat-1", "Red Cap", ClothingType.HAT,
                "/images/hat.png", List.of(), EXISTING_EMBEDDING, List.of("t1")));
        repository.items.add(new ClothingItem("top-2", "Red Shirt", ClothingType.TOP,
                "/images/top2.png", List.of(), EXISTING_EMBEDDING, List.of()));
        repository.tags.add(new Tag("t2", "Casual"));
    }

    private List<String> shownIds() {
        List<String> ids = new ArrayList<>();
        for (ClothingData c : output.last.clothing) {
            ids.add(c.id);
        }
        return ids;
    }

    @Test
    void filterWithNoCriteriaShowsEverything() {
        addFilterItems();

        interactor.filterClothing(null, null, null);

        assertEquals(List.of("top-1", "hat-1", "top-2"), shownIds());
        assertEquals(3, output.last.totalClothing);
        assertEquals("", output.last.message);
    }

    @Test
    void filterBlankCriteriaAreIgnored() {
        addFilterItems();

        interactor.filterClothing("  ", " ", "");

        assertEquals(3, output.last.clothing.size());
    }

    @Test
    void filterByTypeKeepsTotal() {
        addFilterItems();

        interactor.filterClothing(null, "HAT", null);

        assertEquals(List.of("hat-1"), shownIds());
        assertEquals(3, output.last.totalClothing);
    }

    @Test
    void filterByTag() {
        addFilterItems();

        interactor.filterClothing(null, null, "t1");

        assertEquals(List.of("hat-1"), shownIds());
    }

    @Test
    void filterByNameIgnoresCase() {
        addFilterItems();

        interactor.filterClothing("RED", null, null);

        assertEquals(List.of("hat-1", "top-2"), shownIds());
    }

    @Test
    void filterCombinesAllCriteria() {
        addFilterItems();

        interactor.filterClothing("red", "HAT", "t1");

        assertEquals(List.of("hat-1"), shownIds());
    }

    @Test
    void filterWithNoMatchPublishesEmptyList() {
        interactor.filterClothing("zzz", null, null);

        assertTrue(output.last.clothing.isEmpty());
        assertEquals(1, output.last.totalClothing);
    }

    @Test
    void filterUnknownTypeIsAnError() {
        interactor.filterClothing(null, "CAPE", null);

        assertError("Select a valid clothing type.");
    }

    @Test
    void filterUnknownTagIsAnError() {
        interactor.filterClothing(null, null, "gone");

        assertError("This tag no longer exists.");
    }

    @Test
    void rejectedFilterKeepsThePreviousFilter() {
        addFilterItems();
        interactor.filterClothing(null, "HAT", null);
        output.last = null;

        interactor.filterClothing(null, "CAPE", null);
        assertEquals("Select a valid clothing type.", output.error);
        interactor.load();

        assertEquals(List.of("hat-1"), shownIds());
    }

    @Test
    void filterIsKeptAfterOtherOperations() {
        addFilterItems();
        interactor.filterClothing(null, "HAT", null);

        interactor.deleteClothing("top-2");

        assertEquals(List.of("hat-1"), shownIds());
        assertEquals(2, output.last.totalClothing);
    }

    private static final class FakeRepository implements WardrobeRepository {
        final List<ClothingItem> items = new ArrayList<>();
        final List<Tag> tags = new ArrayList<>();
        RuntimeException readFailure;
        RuntimeException saveFailure;
        RuntimeException updateFailure;
        RuntimeException deleteFailure;

        @Override public List<ClothingItem> getClothing() {
            if (readFailure != null) {
                throw readFailure;
            }
            return new ArrayList<>(items);
        }
        @Override public void saveClothing(ClothingItem item) {
            if (saveFailure != null) {
                throw saveFailure;
            }
            items.add(item);
        }
        @Override public void updateClothing(ClothingItem item) {
            if (updateFailure != null) {
                throw updateFailure;
            }
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).getId().equals(item.getId())) {
                    items.set(i, item);
                }
            }
        }
        @Override public void deleteClothing(String clothingId) {
            if (deleteFailure != null) {
                throw deleteFailure;
            }
            items.removeIf(c -> c.getId().equals(clothingId));
        }
        @Override public List<Tag> getTags() {
            return new ArrayList<>(tags);
        }

        @Override public void saveTag(Tag tag) {
            tags.add(tag);
        }
    }

    /** Pretends to cut out the photo: the "PNG" is just the source path's bytes. */
    private static final class FakeBackgroundRemover implements BackgroundRemover {
        @Override public byte[] removeBackground(String sourcePath) {
            if (sourcePath.equals("bad")) {
                throw new IllegalArgumentException(
                        "The image could not be read. Please choose another image.");
            }
            return sourcePath.getBytes(StandardCharsets.UTF_8);
        }
    }

    private static final class FakeImageStore implements ImageStore {
        final List<String> stored = new ArrayList<>();
        final List<String> deleted = new ArrayList<>();

        @Override public String storePng(byte[] png) {
            String sourcePath = new String(png, StandardCharsets.UTF_8);
            stored.add(sourcePath);
            return "stored/" + sourcePath;
        }

        @Override public void delete(String storedPath) {
            deleted.add(storedPath);
        }
    }

    private static final class FakeEmbedder implements ClothingEmbedder {
        final List<String> embedded = new ArrayList<>();

        static Embedding embeddingFor(String path) {
            return new Embedding(new float[] {path.length(), 1f});
        }

        @Override public Embedding embed(String imagePath) {
            if (imagePath.contains("unembeddable")) {
                throw new IllegalArgumentException(
                        "The image could not be read. Please choose another image.");
            }
            embedded.add(imagePath);
            return embeddingFor(imagePath);
        }
    }

    private static final class CapturingOutput implements WardrobeOutputBoundary {
        WardrobeOutputData last;
        String error;

        @Override public void present(WardrobeOutputData data) {
            last = data;
        }

        @Override public void presentError(String message) {
            error = message;
        }

        void reset() {
            last = null;
            error = null;
        }
    }
}
