package entity.specification;

import java.util.Objects;

/** Satisfied when the wrapped rule is not. */
public final class NotSpecification<T> implements Specification<T> {
    private final Specification<T> wrapped;

    public NotSpecification(Specification<T> wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped);
    }

    @Override public boolean isSatisfiedBy(T candidate) {
        return !wrapped.isSatisfiedBy(candidate);
    }
}
