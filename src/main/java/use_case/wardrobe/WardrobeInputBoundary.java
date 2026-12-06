package use_case.wardrobe;

import java.util.List;

public interface WardrobeInputBoundary {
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

    /**
     * Show only the clothing that matches every given criterion. A null or blank criterion is
     * ignored, so all-blank shows the whole wardrobe. The choice is remembered, so later
     * add/edit/delete results keep honouring it. Nothing is stored.
     * @param query part of the name, ignoring case
     * @param type  a ClothingType name such as "HAT"
     * @param tagId id of an existing tag
     */
    void filterClothing(String query, String type, String tagId);

    /** Create a new tag that can be attached to clothing (and outfits). */
    void createTag(String name);
}
