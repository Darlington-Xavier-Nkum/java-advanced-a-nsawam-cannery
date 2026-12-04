package com.amalitech.training.cannery;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

record StressHarness(Path directory, Totals expected) {
  private static final int EXAMPLE_LIMIT = 10;

  void run(int runs, int threads) throws InterruptedException {
    ShiftLogs logs = new ShiftLogs(directory);
    int wrong = 0;
    int crashed = 0;
    for (int index = 0; index < runs; index++) {
      try {
        Totals actual = logs.tally(threads).totals();
        if (!actual.equals(expected)) {
          showFailure(++wrong, index, actual.compareWith(expected));
        }
      } catch (IOException | DirectoryIteratorException | ArithmeticException failure) {
        showFailure(++wrong, index, failure.toString());
      } catch (ExecutionException failure) {
        crashed++;
        showFailure(++wrong, index, "a worker thread crashed: " + failure.getCause());
      }
    }
    System.out.printf("--- %d runs on %d threads: %d wrong, %d with a crashed worker, %d correct%n",
        runs, threads, wrong, crashed, runs - wrong);
    System.out.println(logs.readerCounts());
    if (wrong > 0) {
      throw new IllegalStateException("Stress verification failed");
    }
  }

  private void showFailure(int failureNumber, int run, String message) {
    if (failureNumber <= EXAMPLE_LIMIT) {
      System.out.println("run " + run + ": " + message);
    }
  }
}
