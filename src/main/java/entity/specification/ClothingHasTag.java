package entity.specification;

import entity.ClothingItem;
import java.util.Objects;

/** Satisfied by clothing that carries the given tag. */
public final class ClothingHasTag implements Specification<ClothingItem> {
    private final String tagId;

    public ClothingHasTag(String tagId) {
        this.tagId = Objects.requireNonNull(tagId);
    }

    @Override public boolean isSatisfiedBy(ClothingItem item) {
        return item.getTagIds().contains(tagId);
    }
}
