package com.amalitech.training.cannery;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

final class Tally {
  private final Map<String, Long> shippable = new TreeMap<>();
  private final Set<String> notes = new HashSet<>();
  private long held;

  void record(ProductionRun run) {
    long heldIncrement = switch (run.kind()) {
      case STANDARD -> {
        shippable.merge(run.line(), run.cases(), Long::sum);
        yield 0L;
      }
      case QUALITY_HOLD -> {
        notes.add(run.holdNote());
        yield run.cases();
      }
    };
    held += heldIncrement;
  }

  void merge(Tally partial) {
    partial.shippable.forEach((line, cases) -> shippable.merge(line, cases, Long::sum));
    notes.addAll(partial.notes);
    held += partial.held;
  }

  Totals totals() {
    long grand = shippable.values().stream().mapToLong(Long::longValue).sum();
    return new Totals(grand, held, notes.size(), Map.copyOf(shippable));
  }

  void print() {
    System.out.println("Shippable cases per line:");
    shippable.forEach((line, cases) -> System.out.println("  " + line + ": " + cases));
    System.out.println("Held cases: " + held + " (" + notes.size() + " held runs)");
    System.out.println("Grand shippable total: " + totals().grand());
  }
}
