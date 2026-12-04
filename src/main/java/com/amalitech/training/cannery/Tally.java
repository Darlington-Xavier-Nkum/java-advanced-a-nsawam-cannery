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
        addShippable(run.line(), run.cases());
        yield 0L;
      }
      case QUALITY_HOLD -> {
        notes.add(run.holdNote());
        yield run.cases();
      }
    };
    held = addCases(held, heldIncrement, "Held total");
  }

  void merge(Tally partial) {
    partial.shippable.forEach(this::addShippable);
    notes.addAll(partial.notes);
    held = addCases(held, partial.held, "Held total");
  }

  private void addShippable(String line, long count) {
    shippable.put(line, addCases(shippable.getOrDefault(line, 0L), count, line));
  }

  private long addCases(long previous, long increment, String total) {
    try {
      return Math.addExact(previous, increment);
    } catch (ArithmeticException cause) {
      var failure = new ArithmeticException(total + " exceeds the supported case count");
      failure.initCause(cause);
      throw failure;
    }
  }

  Totals totals() {
    long grand = 0;
    for (long count : shippable.values()) {
      grand = addCases(grand, count, "Grand shippable total");
    }
    return new Totals(grand, held, notes.size(), Map.copyOf(shippable));
  }

  void print() {
    long grand = totals().grand();
    System.out.println("Shippable cases per line:");
    shippable.forEach((line, cases) -> System.out.println("  " + line + ": " + cases));
    System.out.println("Held cases: " + held + " (" + notes.size() + " held runs)");
    System.out.println("Grand shippable total: " + grand);
  }
}
