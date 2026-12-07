package use_case.wardrobe;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import entity.Tag;
import entity.specification.ClothingHasTag;
import entity.specification.ClothingHasType;
import entity.specification.ClothingNameContains;
import entity.specification.Specification;
import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class WardrobeInteractor implements WardrobeInputBoundary {
    private final WardrobeRepository repository;
    private final BackgroundRemover backgroundRemover;
    private final ImageStore imageStore;
    private final ClothingEmbedder embedder;
    private final WardrobeOutputBoundary output;
    // The filter currently applied to what is shown (blank = no restriction).
    private String filterQuery = "";
    private String filterType = "";
    private String filterTagId = "";

    public WardrobeInteractor(WardrobeRepository repository, BackgroundRemover backgroundRemover,
                              ImageStore imageStore, ClothingEmbedder embedder,
                              WardrobeOutputBoundary output) {
        this.repository = repository;
        this.backgroundRemover = backgroundRemover;
        this.imageStore = imageStore;
        this.embedder = embedder;
        this.output = output;
    }

    @Override public void load() {
        run(() -> publish("", false, false));
    }

    @Override public void filterClothing(String query, String type, String tagId) {
        run(() -> {
            String newQuery = query == null ? "" : query;
            String newType = type == null ? "" : type.trim();
            String newTag = tagId == null ? "" : tagId.trim();
            buildFilter(newQuery, newType, newTag);   // validate first so a bad request changes nothing
            filterQuery = newQuery;
            filterType = newType;
            filterTagId = newTag;
            publish("", false, false);
        });
    }

    @Override public void addClothing(String name, String type, String sourceImagePath,
                                      List<String> tagIds) {
        run(() -> {
            String cleanName = requireName(name);
            ClothingType clothingType = parseType(type);
            if (sourceImagePath == null || sourceImagePath.isBlank()) {
                throw new IllegalArgumentException("Select an image of the clothing item.");
            }
            // Validate everything before saving the image so a bad request leaves no stray file.
            List<String> tags = validTagIds(tagIds);
            String storedPath = storeWithoutBackground(sourceImagePath);
            ClothingItem item;
            try {
                Embedding embedding = embedder.embed(storedPath);
                item = new ClothingItem(UUID.randomUUID().toString(), cleanName,
                        clothingType, storedPath, List.of(), embedding, tags);
                repository.saveClothing(item);
            } catch (RuntimeException ex) {
                imageStore.delete(storedPath);   // the item was not saved, so nothing uses the picture
                throw ex;
            }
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
            boolean newImage = newImagePath != null && !newImagePath.isBlank();
            String imagePath = newImage ? storeWithoutBackground(newImagePath) : existing.getImagePath();
            ClothingItem updated;
            try {
                // A new picture needs a new style vector.
                Embedding embedding = newImage ? embedder.embed(imagePath) : existing.getEmbedding();
                updated = new ClothingItem(existing.getId(), cleanName, clothingType,
                        imagePath, existing.getExtractedFeatures(), embedding, tags);
                repository.updateClothing(updated);
            } catch (RuntimeException ex) {
                if (newImage) {
                    imageStore.delete(imagePath);   // the edit failed, so the old picture stays in use
                }
                throw ex;
            }
            if (newImage) {
                imageStore.delete(existing.getImagePath());   // replaced, nothing uses it any more
            }
            publish("Updated \"" + updated.getName() + "\".", false, true);
        });
    }

    /** Every saved clothing picture has its background removed; only that version is kept. */
    private String storeWithoutBackground(String sourceImagePath) {
        byte[] cutout = backgroundRemover.removeBackground(sourceImagePath);
        return imageStore.storePng(cutout);
    }

    @Override public void deleteClothing(String clothingId) {
        run(() -> {
            ClothingItem existing = find(clothingId);
            repository.deleteClothing(existing.getId());
            imageStore.delete(existing.getImagePath());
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

    /** Builds the filter from small rules (type, tag, name). */
    private Specification<ClothingItem> buildFilter(String query, String type, String tagId) {
        Specification<ClothingItem> spec = Specification.all();
        if (!type.isBlank()) {
            spec = spec.and(new ClothingHasType(parseType(type)));
        }
        if (!tagId.isBlank()) {
            if (repository.getTags().stream().noneMatch(t -> t.getId().equals(tagId))) {
                throw new IllegalArgumentException("This tag no longer exists.");
            }
            spec = spec.and(new ClothingHasTag(tagId));
        }
        if (!query.isBlank()) {
            spec = spec.and(new ClothingNameContains(query));
        }
        return spec;
    }

    private void publish(String message, boolean added, boolean updated) {
        List<ClothingItem> everything = repository.getClothing();
        Specification<ClothingItem> shown = buildFilter(filterQuery, filterType, filterTagId);
        List<ClothingData> clothing = everything.stream()
                .filter(shown::isSatisfiedBy)
                .map(c -> new ClothingData(c.getId(), c.getName(),
                        c.getType().name(), c.getImagePath(), c.getTagIds()))
                .collect(Collectors.toList());
        List<TagData> tags = repository.getTags().stream()
                .map(t -> new TagData(t.getId(), t.getName()))
                .collect(Collectors.toList());
        output.present(new WardrobeOutputData(clothing, tags, everything.size(),
                message, added, updated));
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException ex) {
            output.presentError(ex.getMessage());
        } catch (RuntimeException ex) {
            output.presentError("Could not complete the operation. Please retry.");
        }
    }
}
