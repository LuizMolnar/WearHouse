package interface_adapter.clothing_usage;

import use_case.check_clothing_usage.CheckClothingUsageOutputBoundary;
import use_case.check_clothing_usage.CheckClothingUsageOutputData;
import use_case.check_clothing_usage.CheckClothingUsageOutputData.OutfitUsage;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

/** Turns the outfits that use an item into the warning text of the delete confirmation. */
public final class ClothingUsagePresenter implements CheckClothingUsageOutputBoundary {
    private final ClothingUsageViewModel model;

    public ClothingUsagePresenter(ClothingUsageViewModel model) {
        this.model = model;
    }

    @Override public void present(CheckClothingUsageOutputData data) {
        String warning = warning(data.outfits);
        onUi(() -> model.setUsage(data.clothingId, data.isInUse(), warning));
    }

    @Override public void presentError(String message) {
        onUi(() -> model.showError(message));
    }

    /**
     * e.g. It is used in 2 outfits: "Summer", "Beach". It will be removed from them.
     * "Beach" will be deleted because it has no other items.
     */
    static String warning(List<OutfitUsage> outfits) {
        if (outfits.isEmpty()) {
            return "";
        }
        List<String> all = new ArrayList<>();
        List<String> deleted = new ArrayList<>();
        for (OutfitUsage outfit : outfits) {
            all.add(quoted(outfit.name));
            if (outfit.deletedWithItem) {
                deleted.add(quoted(outfit.name));
            }
        }
        boolean one = outfits.size() == 1;
        StringBuilder text = new StringBuilder("It is used in ")
                .append(one ? "1 outfit: " : outfits.size() + " outfits: ")
                .append(String.join(", ", all))
                .append(one ? ". It will be removed from it." : ". It will be removed from them.");
        if (!deleted.isEmpty()) {
            text.append('\n').append(String.join(", ", deleted))
                    .append(deleted.size() == 1 ? " will be deleted because it has no other items."
                            : " will be deleted because they have no other items.");
        }
        return text.toString();
    }

    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    private void onUi(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
