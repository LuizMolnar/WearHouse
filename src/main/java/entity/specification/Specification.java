package entity.specification;

/**
 * A business rule that says whether a candidate matches.
 * Small rules can be combined with {@link #and}, {@link #or} and {@link #not}.
 */
public interface Specification<T> {
    boolean isSatisfiedBy(T candidate);

    default Specification<T> and(Specification<T> other) {
        return new AndSpecification<>(this, other);
    }

    default Specification<T> or(Specification<T> other) {
        return new OrSpecification<>(this, other);
    }

    default Specification<T> not() {
        return new NotSpecification<>(this);
    }

    /** The rule that every candidate satisfies: the starting point when building a filter. */
    static <T> Specification<T> all() {
        return candidate -> true;
    }
}
