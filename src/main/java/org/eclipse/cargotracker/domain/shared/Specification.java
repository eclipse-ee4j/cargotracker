package org.eclipse.cargotracker.domain.shared;

@FunctionalInterface
public interface Specification<T> {

  boolean isSatisfiedBy(T t);

  default Specification<T> and(Specification<T> other) {
    return t -> isSatisfiedBy(t) && other.isSatisfiedBy(t);
  }

  default Specification<T> or(Specification<T> other) {
    return t -> isSatisfiedBy(t) || other.isSatisfiedBy(t);
  }

  default Specification<T> not() {
    return t -> !isSatisfiedBy(t);
  }
}
