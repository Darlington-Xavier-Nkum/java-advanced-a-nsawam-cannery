package com.amalitech.training.cannery;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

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
  private final Map<String, Long> lines = new TreeMap<>();
  private long grand;
  private long held;
  private int notes;

  private SampleGenerator(Path directory) {
    this.directory = directory;
  }

  static Path generate(Path samples) throws IOException {
    Files.createDirectories(samples);
    Path workspace = Files.createTempDirectory(samples, "sample-");
    Path staging = Files.createDirectory(workspace.resolve(".building"));
    new SampleGenerator(staging).writeFixture();
    Files.move(staging, workspace.resolve("data"), StandardCopyOption.ATOMIC_MOVE);
    return workspace;
  }

  private void writeFixture() throws IOException {
    for (int index = 0; index < FILES; index++) {
      writeShift("LINE_" + (char) ('A' + index % LINES), index / LINES + 1);
    }
    StringBuilder expected = new StringBuilder(grand + "," + held + "," + notes + "\n");
    lines.forEach((line, count) -> expected.append(line).append(',').append(count).append('\n'));
    Files.writeString(directory.resolve("EXPECTED.txt"), expected);
  }

  private void writeShift(String line, int shift) throws IOException {
    StringBuilder rows = new StringBuilder();
    for (int run = 1; run <= RUNS_PER_SHIFT; run++) {
      int cases = MIN_CASES + random.nextInt(CASE_VARIANTS);
      ProductionRun.Kind kind = recordSample(line, cases);
      rows.append(line).append(',').append(line).append("-S").append(shift).append('-').append(run)
          .append(',').append(kind).append(',').append(cases).append('\n');
    }
    String name = String.format(Locale.ROOT, "%s_shift%02d.log", line, shift);
    Files.writeString(directory.resolve(name), rows);
  }

  private ProductionRun.Kind recordSample(String line, int cases) {
    if (random.nextInt(HOLD_ODDS) == 0) {
      held += cases;
      notes++;
      return ProductionRun.Kind.QUALITY_HOLD;
    }
    grand += cases;
    lines.merge(line, (long) cases, Long::sum);
    return ProductionRun.Kind.STANDARD;
  }
}
