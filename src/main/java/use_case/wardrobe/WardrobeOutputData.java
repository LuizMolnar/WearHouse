package use_case.wardrobe;

import use_case.outfit.OutfitOutputData.ClothingData;
import use_case.outfit.OutfitOutputData.TagData;
import java.util.List;

/**
 * Plain immutable response data: no Swing components or database objects.
 * {@code clothing} holds only the items that match the current filter.
 */
public final class WardrobeOutputData {
    public final List<ClothingData> clothing;
    public final List<TagData> tags;
    /** How many items the wardrobe holds in total, whatever the filter hides. */
    public final int totalClothing;
    public final String message;
    /** True only right after a new item was saved (closes the Add dialog). */
    public final boolean itemAdded;
    /** True only right after an item was edited or deleted (closes the Edit dialog). */
    public final boolean itemUpdated;

    public WardrobeOutputData(List<ClothingData> clothing, List<TagData> tags, int totalClothing,
                              String message, boolean itemAdded, boolean itemUpdated) {
        this.clothing = List.copyOf(clothing);
        this.tags = List.copyOf(tags);
        this.totalClothing = totalClothing;
        this.message = message;
        this.itemAdded = itemAdded;
        this.itemUpdated = itemUpdated;
    }
}
