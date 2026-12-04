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
    long cases = Long.parseLong(fields[3]);
    if (cases < 0) {
      throw new IllegalArgumentException("Case count must be nonnegative");
    }
    return new ProductionRun(fields[0], fields[1], Kind.valueOf(fields[2]), cases);
  }

  String holdNote() {
    return "Held: " + cases + " cases on " + line + ", run " + id;
  }
}
