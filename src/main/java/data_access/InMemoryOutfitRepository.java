package data_access;

import entity.*;
import use_case.outfit.OutfitRepository;
import use_case.add_clothing.WardrobeRepository;
import java.util.*;

/** Demo adapter only. All data is lost when the process exits. */
public final class InMemoryOutfitRepository implements OutfitRepository, WardrobeRepository {
    private final List<ClothingItem> clothing;
    private final Map<String, Outfit> outfits = new LinkedHashMap<>();
    private final Map<String, Tag> tags = new LinkedHashMap<>();

    public InMemoryOutfitRepository(List<ClothingItem> clothing) {
        this.clothing = new ArrayList<>(clothing);
    }
    public List<ClothingItem> getClothing() { return List.copyOf(clothing); }
    public void saveClothing(ClothingItem item) { clothing.add(item); }
    public void updateClothing(ClothingItem item) {
        for (int i = 0; i < clothing.size(); i++) {
            if (clothing.get(i).getId().equals(item.getId())) {
                clothing.set(i, item);
                return;
            }
        }
    }
    /** Same contract as SqliteRepository: also removes the item from outfits, deleting empty ones. */
    public void deleteClothing(String clothingId) {
        clothing.removeIf(c -> c.getId().equals(clothingId));
        for (Outfit outfit : new ArrayList<>(outfits.values())) {
            if (!outfit.getClothingIds().contains(clothingId)) continue;
            List<String> remaining = new ArrayList<>(outfit.getClothingIds());
            remaining.remove(clothingId);
            if (remaining.isEmpty()) {
                outfits.remove(outfit.getId());
            } else {
                outfits.put(outfit.getId(), new Outfit(outfit.getId(), outfit.getName(),
                        remaining, outfit.getTagIds()));
            }
        }
    }
    public List<Outfit> getOutfits() { return new ArrayList<>(outfits.values()); }
    public List<Tag> getTags() { return new ArrayList<>(tags.values()); }
    public void saveOutfit(Outfit outfit) { outfits.put(outfit.getId(), outfit); }
    public void saveTag(Tag tag) { tags.put(tag.getId(), tag); }
    public void deleteOutfit(String id) { outfits.remove(id); }
}
