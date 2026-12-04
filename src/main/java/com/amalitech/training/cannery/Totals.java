package com.amalitech.training.cannery;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

record Totals(long grand, long held, int notes, Map<String, Long> lines) {
  String compareWith(Totals expected) {
    return "grand " + grand + " (expected " + expected.grand + "), held cases " + held
        + " (expected " + expected.held + "), held-run notes " + notes
        + " (expected " + expected.notes + "), lines " + new TreeMap<>(lines)
        + " (expected " + expected.lines + ")";
  }

  static Totals parse(List<String> rows) {
    String[] fields = fields(rows.getFirst(), 3);
    long grand = Long.parseLong(fields[0]);
    Map<String, Long> lines = new TreeMap<>();
    for (String row : rows.subList(1, rows.size())) {
      String[] line = fields(row, 2);
      if (line[0].isBlank() || lines.put(line[0], Long.parseLong(line[1])) != null) {
        throw new IllegalArgumentException("Missing or duplicate expected line: " + row);
      }
    }
    if (grand != 0 && lines.isEmpty()) {
      throw new IllegalArgumentException("Missing line totals in EXPECTED.txt");
    }
    return new Totals(grand, Long.parseLong(fields[1]),
        Integer.parseInt(fields[2]), lines);
  }

  private static String[] fields(String row, int count) {
    String[] values = row.split(",", -1);
    if (values.length != count) {
      throw new IllegalArgumentException("Invalid EXPECTED.txt row: " + row);
    }
    return values;
  }
}
