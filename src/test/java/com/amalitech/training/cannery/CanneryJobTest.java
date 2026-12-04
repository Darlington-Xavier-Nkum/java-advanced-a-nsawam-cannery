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
        """, run());
  }

  @ParameterizedTest
  @ValueSource(strings = {"X", ",1,STANDARD,1", "X,,STANDARD,2", "X,2,REWORK,1", "X,2,STANDARD,x"})
  void identifiesInvalidRecordByFileAndRow(String invalid) throws Exception {
    Path file = directory.resolve("bad.log");
    Files.writeString(file, "X,1,STANDARD,2\n" + invalid);
    var failure = assertThrows(ExecutionException.class, () -> run("run"));
    assertTrue(failure.getCause().getMessage().contains(file + ":2"));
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
    String output = run("stress", "1", "1");
    assertTrue(output.contains("1 wrong, 1 with a crashed worker, 0 correct"));
    assertTrue(output.contains("opened: 1, closed: 1"));
  }

  @Test
  void limitsMismatchDetailsToTenRuns() throws Exception {
    Files.writeString(directory.resolve("EXPECTED.txt"), "1,0,0");
    String output = run("stress", "11", "1");
    assertTrue(output.contains("run 9: grand 0 (expected 1)"));
    assertFalse(output.contains("run 10:"));
    assertTrue(output.contains("11 wrong"));
  }

  @Test
  void usesDefaultStressSettings() throws Exception {
    Files.writeString(directory.resolve("EXPECTED.txt"), "0,0,0");
    assertTrue(run("stress").contains("200 runs on 16 threads: 0 wrong"));
  }

  @Test
  void regeneratesTheSuppliedFixture() throws Exception {
    Files.writeString(directory.resolve("old.log"), "");
    run("generate");
    assertFalse(Files.exists(directory.resolve("old.log")));
    try (var originals = Files.list(Path.of("data"))) {
      for (Path original : originals.toList()) {
        assertEquals(-1L, Files.mismatch(original, directory.resolve(original.getFileName())));
      }
    }
  }

  private String run(String... args) throws Exception {
    var bytes = new ByteArrayOutputStream();
    PrintStream previous = System.out;
    try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
      System.setOut(output);
      new CanneryJob(directory).run(args);
    } finally {
      System.setOut(previous);
    }
    return bytes.toString(StandardCharsets.UTF_8);
  }
}
