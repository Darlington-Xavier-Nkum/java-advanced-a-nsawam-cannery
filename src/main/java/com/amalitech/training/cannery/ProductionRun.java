package com.amalitech.training.cannery;

record ProductionRun(String line, String id, Kind kind, long cases) {
  enum Kind {
    STANDARD, QUALITY_HOLD
  }

  static ProductionRun parse(String row) {
    String[] fields = row.split(",", -1);
    if (fields.length != 4 || fields[0].isBlank() || fields[1].isBlank()) {
      throw new IllegalArgumentException("Expected line, run ID, kind and case count");
    }
    return new ProductionRun(fields[0], fields[1], parseKind(fields[2]), parseCases(fields[3]));
  }

  private static Kind parseKind(String value) {
    try {
      return Kind.valueOf(value);
    } catch (IllegalArgumentException cause) {
      throw new IllegalArgumentException("Unknown run kind: " + value, cause);
    }
  }

  private static long parseCases(String value) {
    long cases;
    try {
      cases = Long.parseLong(value);
    } catch (NumberFormatException cause) {
      throw new IllegalArgumentException("Invalid case count: " + value, cause);
    }
    if (cases < 0) {
      throw new IllegalArgumentException("Case count must be nonnegative");
    }
    return cases;
  }

  String holdNote() {
    return "Held: " + cases + " cases on " + line + ", run " + id;
  }
}
