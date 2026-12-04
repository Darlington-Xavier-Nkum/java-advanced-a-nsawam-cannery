package com.amalitech.training.cannery;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Random;

final class SampleGenerator {
  private static final int FILES = 150;
  private static final int LINES = 3;
  private static final int RUNS_PER_SHIFT = 60;
  private static final int MIN_CASES = 40;
  private static final int CASE_VARIANTS = 121;
  private static final int HOLD_ODDS = 12;
  private static final int SEED = 42;
  private final Path directory;
  private final Random random = new Random(SEED);
  private long grand;
  private long held;
  private int notes;

  private SampleGenerator(Path directory) {
    this.directory = directory;
  }

  static void generate(Path directory) throws IOException {
    new SampleGenerator(directory).writeFixture();
  }

  private void writeFixture() throws IOException {
    Files.createDirectories(directory);
    try (var files = Files.newDirectoryStream(directory, "*.log")) {
      for (Path file : files) {
        Files.delete(file);
      }
    }
    for (int index = 0; index < FILES; index++) {
      writeShift("LINE_" + (char) ('A' + index % LINES), index / LINES + 1);
    }
    Files.writeString(directory.resolve("EXPECTED.txt"), grand + "," + held + "," + notes + "\n");
    System.out.printf("Generated %d files. Expected: grand total %d, held cases %d, "
        + "%d held-run notes.%n", FILES, grand, held, notes);
  }

  private void writeShift(String line, int shift) throws IOException {
    StringBuilder rows = new StringBuilder();
    for (int run = 1; run <= RUNS_PER_SHIFT; run++) {
      int cases = MIN_CASES + random.nextInt(CASE_VARIANTS);
      ProductionRun.Kind kind = countSample(cases);
      rows.append(line).append(',').append(line).append("-S").append(shift).append('-').append(run)
          .append(',').append(kind).append(',').append(cases).append('\n');
    }
    String name = String.format(Locale.ROOT, "%s_shift%02d.log", line, shift);
    Files.writeString(directory.resolve(name), rows);
  }

  private ProductionRun.Kind countSample(int cases) {
    if (random.nextInt(HOLD_ODDS) == 0) {
      held += cases;
      notes++;
      return ProductionRun.Kind.QUALITY_HOLD;
    }
    grand += cases;
    return ProductionRun.Kind.STANDARD;
  }
}
