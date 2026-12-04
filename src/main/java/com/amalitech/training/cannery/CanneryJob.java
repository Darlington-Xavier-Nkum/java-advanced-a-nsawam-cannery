package com.amalitech.training.cannery;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

public record CanneryJob(Path directory) {
  private static final int NIGHTLY_WORKERS = 8;
  private static final int STRESS_RUNS = 200;
  private static final int STRESS_WORKERS = 16;
  private static final int EXAMPLE_LIMIT = 10;

  public void run(String[] args) throws IOException, InterruptedException, ExecutionException {
    String command = args.length == 0 ? "run" : args[0];
    int maximumArgs = command.equals("stress") ? 3 : 1;
    if (args.length > maximumArgs) {
      throw new IllegalArgumentException("Too many arguments for " + command);
    }
    switch (command) {
      case "generate" -> {
        Path samples = directory.resolveSibling("target").resolve("samples");
        System.out.println(SampleGenerator.generate(samples).toAbsolutePath());
      }
      case "stress" -> stress(argument(args, 1, STRESS_RUNS), argument(args, 2, STRESS_WORKERS));
      case "run" -> new ShiftLogs(directory).tally(NIGHTLY_WORKERS).print();
      default -> throw new IllegalArgumentException("Unknown command: " + command);
    }
  }

  private int argument(String[] args, int index, int fallback) {
    int value = args.length > index ? Integer.parseInt(args[index]) : fallback;
    if (value < 1) {
      throw new IllegalArgumentException("Stress runs and workers must be positive");
    }
    return value;
  }

  private void stress(int runs, int threads) throws IOException, InterruptedException {
    Totals expected = Totals.parse(Files.readAllLines(directory.resolve("EXPECTED.txt")));
    ShiftLogs logs = new ShiftLogs(directory);
    int wrong = 0;
    int crashed = 0;
    for (int index = 0; index < runs; index++) {
      try {
        Totals actual = logs.tally(threads).totals();
        if (!actual.equals(expected)) {
          show(wrong++, index, actual.compareWith(expected));
        }
      } catch (ExecutionException failure) {
        crashed++;
        show(wrong++, index, "a worker thread crashed: " + failure.getCause());
      }
    }
    System.out.printf("--- %d runs on %d threads: %d wrong, %d with a crashed worker, %d correct%n",
        runs, threads, wrong, crashed, runs - wrong);
    System.out.println(logs.readerCounts());
    if (wrong > 0) {
      throw new IllegalStateException("Stress verification failed");
    }
  }

  private void show(int previous, int run, String message) {
    if (previous < EXAMPLE_LIMIT) {
      System.out.println("run " + run + ": " + message);
    }
  }
}
