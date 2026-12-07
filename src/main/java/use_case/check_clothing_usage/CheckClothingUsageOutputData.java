package use_case.check_clothing_usage;

import java.util.List;

/** The outfits that contain one clothing item, in the order they were created. */
public final class CheckClothingUsageOutputData {
    /** One outfit that uses the item. */
    public static final class OutfitUsage {
        public final String id;
        public final String name;
        /** True if the item is the outfit's only piece, so deleting the item deletes the outfit too. */
        public final boolean deletedWithItem;

        public OutfitUsage(String id, String name, boolean deletedWithItem) {
            this.id = id;
            this.name = name;
            this.deletedWithItem = deletedWithItem;
        }
    }

    public final String clothingId;
    public final List<OutfitUsage> outfits;

    public CheckClothingUsageOutputData(String clothingId, List<OutfitUsage> outfits) {
        this.clothingId = clothingId;
        this.outfits = List.copyOf(outfits);
    }

    public boolean isInUse() {
        return !outfits.isEmpty();
    }
}
