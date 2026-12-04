package com.amalitech.training.cannery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CanneryJobTest {
  @TempDir
  Path directory;

  @Test
  void printsSortedLineTotalsAndCountsDuplicateHeldCasesOncePerRow() throws Exception {
    Files.writeString(directory.resolve("one.log"), "B,1,STANDARD,2\nA,2,QUALITY_HOLD,5\n");
    Files.writeString(directory.resolve("two.log"), "A,3,STANDARD,4\nA,2,QUALITY_HOLD,5\n");
    assertEquals("""
        Shippable cases per line:
          A: 4
          B: 2
        Held cases: 10 (1 held runs)
        Grand shippable total: 6
        """.lines().toList(), run().lines().toList());
  }

  @ParameterizedTest
  @ValueSource(strings = {"X", ",1,STANDARD,1", "X,,STANDARD,2", "X,2,REWORK,1",
      "X,2,STANDARD,x", "X,2,STANDARD,-3", "X,2,QUALITY_HOLD,-1"})
  void identifiesInvalidRecordByFileAndRow(String invalid) throws Exception {
    Path file = directory.resolve("bad.log");
    Files.writeString(file, "X,1,STANDARD,2\n" + invalid);
    var failure = assertThrows(ExecutionException.class, () -> run("run"));
    assertTrue(failure.getCause().getMessage().contains(file + ":2"));
  }

  @Test
  void acceptsAZeroCaseRun() throws Exception {
    Files.writeString(directory.resolve("empty-shift.log"), "A,1,STANDARD,0");
    assertTrue(run("run").lines().anyMatch("  A: 0"::equals));
  }

  @Test
  void reportsUnreadableLogPath() throws Exception {
    Path file = directory.resolve("missing.log");
    Files.createDirectory(file);
    var failure = assertThrows(ExecutionException.class, () -> run("run"));
    assertTrue(failure.getCause().getMessage().contains(file.toString()));
  }

  @Test
  void countsWorkerFailureAndClosesReader() throws Exception {
    Files.writeString(directory.resolve("bad.log"), "invalid");
    Files.writeString(directory.resolve("EXPECTED.txt"), "0,0,0");
    String output = failedStress("1", "1");
    assertTrue(output.contains("1 wrong, 1 with a crashed worker, 0 correct"));
    assertTrue(output.contains("opened: 1, closed: 1"));
  }

  @Test
  void limitsMismatchDetailsToTenRuns() throws Exception {
    Files.writeString(directory.resolve("EXPECTED.txt"), "1,0,0\nA,1");
    String output = failedStress("11", "1");
    assertTrue(output.contains("run 9: grand 0 (expected 1)"));
    assertFalse(output.contains("run 10:"));
    assertTrue(output.contains("11 wrong"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1,0,0", "1,0", "1,0,0\nA,1,extra", "1,0,0\n,1", "1,0,0\nA,1\nA,1"})
  void rejectsIncompleteOrAmbiguousReferences(String reference) throws Exception {
    Files.writeString(directory.resolve("EXPECTED.txt"), reference);
    assertThrows(IllegalArgumentException.class, () -> run("stress", "1", "1"));
  }

  @Test
  void usesDefaultStressSettings() throws Exception {
    Files.writeString(directory.resolve("EXPECTED.txt"), "0,0,0");
    assertTrue(run("stress").contains("200 runs on 16 threads: 0 wrong"));
  }

  @Test
  void regeneratesTheSuppliedFixture() throws Exception {
    Path originalData = Files.createDirectory(directory.resolve("data"));
    Path old = Files.writeString(originalData.resolve("old.log"), "original");
    var job = new CanneryJob(originalData);
    String output = capture(() -> job.run(new String[] {"generate"}));
    Path generated = Path.of(output.strip()).resolve("data");
    assertEquals("original", Files.readString(old));
    try (var originals = Files.list(Path.of("data"))) {
      for (Path original : originals.toList()) {
        assertEquals(-1L, Files.mismatch(original, generated.resolve(original.getFileName())));
      }
    }
  }

  @Test
  void detectsCasesAssignedToAnotherLine() throws Exception {
    Files.writeString(directory.resolve("EXPECTED.txt"), "7,0,0\nA,7\n");
    Files.writeString(directory.resolve("one.log"), "B,1,STANDARD,7\n");
    String summary = failedStress("1", "2");
    assertTrue(summary.contains("lines {B=7} (expected {A=7})"));
    assertTrue(summary.contains("1 wrong"));
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "rnu", "run 1", "stress 1 1 extra", "stress -1", "stress 1 0", "stress x"})
  void rejectsInvalidArguments(String command) {
    assertThrows(IllegalArgumentException.class, () -> run(command.split(" ")));
  }

  private String failedStress(String runs, String workers) throws Exception {
    return capture(() -> assertThrows(IllegalStateException.class,
        () -> new CanneryJob(directory).run(new String[] {"stress", runs, workers})));
  }

  private String run(String... args) throws Exception {
    return capture(() -> new CanneryJob(directory).run(args));
  }

  private String capture(Command operation) throws Exception {
    var bytes = new ByteArrayOutputStream();
    PrintStream previous = System.out;
    try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
      System.setOut(output);
      operation.execute();
    } finally {
      System.setOut(previous);
    }
    return bytes.toString(StandardCharsets.UTF_8);
  }

  private interface Command {
    void execute() throws Exception;
  }
}
