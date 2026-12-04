package com.amalitech.training.cannery;

record Totals(long grand, long held, int notes) {
  String compareWith(Totals expected) {
    return "grand " + grand + " (expected " + expected.grand + "), held cases " + held
        + " (expected " + expected.held + "), held-run notes " + notes
        + " (expected " + expected.notes + ")";
  }

  static Totals parse(String row) {
    String[] fields = row.strip().split(",");
    return new Totals(Long.parseLong(fields[0]), Long.parseLong(fields[1]),
        Integer.parseInt(fields[2]));
  }
}
