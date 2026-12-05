package use_case.add_clothing;

import java.util.List;

public interface AddClothingInputBoundary {
    /** Publish the current wardrobe to the presenter. */
    void load();

    /** Validate, store the image, and save a new clothing item with optional tags (UC1). */
    void addClothing(String name, String type, String sourceImagePath, List<String> tagIds);

    /**
     * Change the name, type, tags and optionally the image of an existing item.
     * A null or blank newImagePath keeps the current image.
     */
    void editClothing(String clothingId, String name, String type, String newImagePath,
                      List<String> tagIds);

    /** Remove an existing item from the wardrobe. */
    void deleteClothing(String clothingId);

    /** Create a new tag that can be attached to clothing (and outfits). */
    void createTag(String name);
}
