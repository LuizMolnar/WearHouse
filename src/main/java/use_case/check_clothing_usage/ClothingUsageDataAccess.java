package use_case.check_clothing_usage;

import entity.Outfit;

import java.util.List;

/** Read-only access to the outfits, used to warn before a clothing item is deleted. */
public interface ClothingUsageDataAccess {
    List<Outfit> getOutfits();
}
