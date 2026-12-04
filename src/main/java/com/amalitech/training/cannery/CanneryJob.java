package com.amalitech.training.cannery;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

public record CanneryJob(Path directory) {
  private static final int NIGHTLY_WORKERS = 8;
  private static final int STRESS_RUNS = 200;
  private static final int STRESS_WORKERS = 16;
  private static final String USAGE = "Usage: BatchTally [run [workers] | stress [runs [workers]]"
      + " | generate]";

  public void run(String[] args) throws IOException, InterruptedException, ExecutionException {
    String command = args.length == 0 ? "run" : args[0];
    int maximumArgs = switch (command) {
      case "run" -> 2;
      case "stress" -> 3;
      default -> 1;
    };
    if (args.length > maximumArgs) {
      throw new IllegalArgumentException(USAGE);
    }
    switch (command) {
      case "generate" -> {
        Path samples = directory.resolveSibling("target").resolve("samples");
        System.out.println(SampleGenerator.generate(samples).toAbsolutePath());
      }
      case "stress" -> {
        int runs = argument(args, 1, STRESS_RUNS);
        int workers = argument(args, 2, STRESS_WORKERS);
        Totals expected = Totals.parse(Files.readAllLines(directory.resolve("EXPECTED.txt")));
        new StressHarness(directory, expected).run(runs, workers);
      }
      case "run" -> new ShiftLogs(directory).tally(argument(args, 1, NIGHTLY_WORKERS)).print();
      default -> throw new IllegalArgumentException("Unknown command: " + command + ". " + USAGE);
    }
  }

  private int argument(String[] args, int index, int fallback) {
    int value;
    try {
      value = args.length > index ? Integer.parseInt(args[index]) : fallback;
    } catch (NumberFormatException cause) {
      throw new IllegalArgumentException("Expected an integer. " + USAGE, cause);
    }
    if (value < 1) {
      throw new IllegalArgumentException("Runs and workers must be positive");
    }
    return value;
  }
}
