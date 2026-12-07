package use_case.check_clothing_usage;

import entity.Outfit;
import use_case.check_clothing_usage.CheckClothingUsageOutputData.OutfitUsage;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the outfits that contain a clothing item. Read-only: the deletion itself is
 * still the wardrobe use case's single deleteClothing.
 */
public final class CheckClothingUsageInteractor implements CheckClothingUsageInputBoundary {
    static final String NO_ITEM = "Choose a clothing item first.";
    static final String UNAVAILABLE = "Could not check which outfits use this item. Please retry.";

    private final ClothingUsageDataAccess dataAccess;
    private final CheckClothingUsageOutputBoundary output;

    public CheckClothingUsageInteractor(ClothingUsageDataAccess dataAccess,
                                        CheckClothingUsageOutputBoundary output) {
        this.dataAccess = dataAccess;
        this.output = output;
    }

    @Override public void checkUsage(String clothingId) {
        if (clothingId == null || clothingId.isBlank()) {
            output.presentError(NO_ITEM);
            return;
        }
        List<Outfit> outfits;
        try {
            outfits = dataAccess.getOutfits();
        } catch (RuntimeException ex) {
            output.presentError(UNAVAILABLE);
            return;
        }
        List<OutfitUsage> usages = new ArrayList<>();
        for (Outfit outfit : outfits) {
            List<String> pieces = outfit.getClothingIds();
            if (pieces.contains(clothingId)) {
                // Deleting the item removes it from the outfit; an outfit with nothing left is deleted.
                boolean onlyPiece = pieces.stream().allMatch(clothingId::equals);
                usages.add(new OutfitUsage(outfit.getId(), outfit.getName(), onlyPiece));
            }
        }
        output.present(new CheckClothingUsageOutputData(clothingId, usages));
    }
}
