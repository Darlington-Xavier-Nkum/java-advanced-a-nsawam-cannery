package com.amalitech.training.cannery;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

final class ShiftLogs {
  private final Path directory;
  private final AtomicLong opened = new AtomicLong();
  private final AtomicLong closed = new AtomicLong();

  ShiftLogs(Path directory) {
    this.directory = directory;
  }

  Tally tally(int threads) throws IOException, InterruptedException, ExecutionException {
    List<Future<Tally>> partials = new ArrayList<>();
    try (var files = Files.newDirectoryStream(directory, "*.log");
        var workers = Executors.newFixedThreadPool(threads)) {
      for (Path file : files) {
        partials.add(workers.submit(() -> read(file)));
      }
      Tally total = new Tally();
      for (var partial : partials) {
        total.merge(partial.get());
      }
      return total;
    }
  }

  private Tally read(Path file) throws IOException {
    Tally tally = new Tally();
    int number = 0;
    try (var reader = openReader(file)) {
      String row;
      while ((row = reader.readLine()) != null) {
        number++;
        tally.record(ProductionRun.parse(row));
      }
    } catch (IllegalArgumentException | ArithmeticException cause) {
      String location = file + ":" + number;
      throw new IOException("Invalid record at " + location + ": " + cause.getMessage(), cause);
    } catch (IOException cause) {
      throw new IOException("Could not read " + file, cause);
    }
    return tally;
  }

  private BufferedReader openReader(Path file) throws IOException {
    var reader = new BufferedReader(new FileReader(file.toFile(), StandardCharsets.UTF_8)) {
      @Override
      public void close() throws IOException {
        super.close();
        closed.incrementAndGet();
      }
    };
    opened.incrementAndGet();
    return reader;
  }

  String readerCounts() {
    return "--- log readers opened: " + opened.get() + ", closed: " + closed.get();
  }
}
