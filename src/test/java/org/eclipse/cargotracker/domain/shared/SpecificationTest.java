package org.eclipse.cargotracker.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SpecificationTest {
  private final Specification<Integer> positive = n -> n > 0;
  private final Specification<Integer> even = n -> n % 2 == 0;

  @Test
  void andRequiresBoth() {
    assertThat(positive.and(even).isSatisfiedBy(4)).isTrue();
    assertThat(positive.and(even).isSatisfiedBy(3)).isFalse();
  }

  @Test
  void orRequiresOne() {
    assertThat(positive.or(even).isSatisfiedBy(-2)).isTrue();
    assertThat(positive.or(even).isSatisfiedBy(-3)).isFalse();
  }

  @Test
  void notNegates() {
    assertThat(positive.not().isSatisfiedBy(-1)).isTrue();
  }
}
