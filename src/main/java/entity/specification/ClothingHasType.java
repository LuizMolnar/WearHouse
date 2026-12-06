package entity.specification;

import entity.ClothingItem;
import entity.ClothingType;
import java.util.Objects;

/** Satisfied by clothing of the given type. */
public final class ClothingHasType implements Specification<ClothingItem> {
    private final ClothingType type;

    public ClothingHasType(ClothingType type) {
        this.type = Objects.requireNonNull(type);
    }

    @Override public boolean isSatisfiedBy(ClothingItem item) {
        return item.getType() == type;
    }
}
