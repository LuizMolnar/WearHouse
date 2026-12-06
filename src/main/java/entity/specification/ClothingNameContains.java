package entity.specification;

import entity.ClothingItem;

/** Satisfied by clothing whose name contains the text, ignoring case and surrounding spaces. */
public final class ClothingNameContains implements Specification<ClothingItem> {
    private final String text;

    public ClothingNameContains(String text) {
        this.text = text == null ? "" : text.trim().toLowerCase();
    }

    @Override public boolean isSatisfiedBy(ClothingItem item) {
        return item.getName().toLowerCase().contains(text);
    }
}
