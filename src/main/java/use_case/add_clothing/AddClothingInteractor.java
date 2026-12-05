package use_case.add_clothing;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import entity.Tag;
import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class AddClothingInteractor implements AddClothingInputBoundary {
    private final WardrobeRepository repository;
    private final ImageStore imageStore;
    private final ClothingEmbedder embedder;
    private final WardrobeOutputBoundary output;

    public AddClothingInteractor(WardrobeRepository repository, ImageStore imageStore,
                                 ClothingEmbedder embedder, WardrobeOutputBoundary output) {
        this.repository = repository;
        this.imageStore = imageStore;
        this.embedder = embedder;
        this.output = output;
    }

    @Override public void load() {
        run(() -> publish("", false, false));
    }

    @Override public void addClothing(String name, String type, String sourceImagePath,
                                      List<String> tagIds) {
        run(() -> {
            String cleanName = requireName(name);
            ClothingType clothingType = parseType(type);
            if (sourceImagePath == null || sourceImagePath.isBlank()) {
                throw new IllegalArgumentException("Select an image of the clothing item.");
            }
            // Validate everything before copying the image so a failure leaves no stray file.
            List<String> tags = validTagIds(tagIds);
            String storedPath = imageStore.store(sourceImagePath);
            Embedding embedding = embedder.embed(storedPath);
            ClothingItem item = new ClothingItem(UUID.randomUUID().toString(), cleanName,
                    clothingType, storedPath, List.of(), embedding, tags);
            repository.saveClothing(item);
            publish("Added \"" + item.getName() + "\" to your wardrobe.", true, false);
        });
    }

    @Override public void editClothing(String clothingId, String name, String type,
                                       String newImagePath, List<String> tagIds) {
        run(() -> {
            String cleanName = requireName(name);
            ClothingType clothingType = parseType(type);
            List<String> tags = validTagIds(tagIds);
            ClothingItem existing = find(clothingId);
            String imagePath = existing.getImagePath();
            Embedding embedding = existing.getEmbedding();
            if (newImagePath != null && !newImagePath.isBlank()) {
                imagePath = imageStore.store(newImagePath);
                embedding = embedder.embed(imagePath);   // a new picture needs a new style vector
            }
            ClothingItem updated = new ClothingItem(existing.getId(), cleanName, clothingType,
                    imagePath, existing.getExtractedFeatures(), embedding, tags);
            repository.updateClothing(updated);
            publish("Updated \"" + updated.getName() + "\".", false, true);
        });
    }

    @Override public void deleteClothing(String clothingId) {
        run(() -> {
            ClothingItem existing = find(clothingId);
            repository.deleteClothing(existing.getId());
            publish("Deleted \"" + existing.getName() + "\" from your wardrobe.", false, true);
        });
    }

    @Override public void createTag(String name) {
        run(() -> {
            Tag tag = new Tag(UUID.randomUUID().toString(), name);
            if (repository.getTags().stream()
                    .anyMatch(t -> t.getName().equalsIgnoreCase(tag.getName()))) {
                throw new IllegalArgumentException("A tag with this name already exists.");
            }
            repository.saveTag(tag);
            publish("Tag created. Select it to add it to your clothing.", false, false);
        });
    }

    private String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Enter a name for the clothing item.");
        }
        return name.trim();
    }

    private ClothingType parseType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Select a clothing type.");
        }
        try {
            return ClothingType.valueOf(type);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Select a valid clothing type.");
        }
    }

    /** Removes duplicates and makes sure every tag id still exists. */
    private List<String> validTagIds(List<String> tagIds) {
        List<String> tags = new ArrayList<>(new LinkedHashSet<>(tagIds == null ? List.of() : tagIds));
        Set<String> existing = repository.getTags().stream()
                .map(Tag::getId).collect(Collectors.toSet());
        if (!existing.containsAll(tags)) {
            throw new IllegalArgumentException("A selected tag no longer exists. Reload and try again.");
        }
        return tags;
    }

    private ClothingItem find(String clothingId) {
        return repository.getClothing().stream()
                .filter(c -> c.getId().equals(clothingId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "This clothing item no longer exists. Refresh and try again."));
    }

    private void publish(String message, boolean added, boolean updated) {
        List<ClothingData> clothing = repository.getClothing().stream()
                .map(c -> new ClothingData(c.getId(), c.getName(),
                        c.getType().name(), c.getImagePath(), c.getTagIds()))
                .collect(Collectors.toList());
        List<TagData> tags = repository.getTags().stream()
                .map(t -> new TagData(t.getId(), t.getName()))
                .collect(Collectors.toList());
        output.present(new WardrobeOutputData(clothing, tags, message, added, updated));
    }

    private void run(Runnable action) {
        try { action.run(); }
        catch (IllegalArgumentException ex) { output.presentError(ex.getMessage()); }
        catch (RuntimeException ex) { output.presentError("Could not complete the operation. Please retry."); }
    }
}
