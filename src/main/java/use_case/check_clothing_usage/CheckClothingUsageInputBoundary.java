package use_case.check_clothing_usage;

/** Asks which outfits use a clothing item, so the UI can warn before deleting it. */
public interface CheckClothingUsageInputBoundary {
    void checkUsage(String clothingId);
}
