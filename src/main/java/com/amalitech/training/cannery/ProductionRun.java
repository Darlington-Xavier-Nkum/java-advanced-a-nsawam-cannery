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
    return new ProductionRun(fields[0], fields[1], Kind.valueOf(fields[2]),
        Long.parseLong(fields[3]));
  }

  String holdNote() {
    return "Held: " + cases + " cases on " + line + ", run " + id;
  }
}
