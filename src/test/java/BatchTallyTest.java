import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BatchTallyTest {
  @ParameterizedTest
  @ValueSource(strings = {"B,1,STANDARD,7", "bad row"})
  void exitsUnsuccessfullyAfterPrintingTheStressSummary(String row, @TempDir Path root)
      throws Exception {
    Path data = Files.createDirectory(root.resolve("data"));
    Files.writeString(data.resolve("one.log"), row);
    Files.writeString(data.resolve("EXPECTED.txt"), "7,0,0\nA,7\n");
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classes = Path.of(BatchTally.class.getProtectionDomain().getCodeSource()
        .getLocation().toURI()).toString();
    Process process = new ProcessBuilder(java, "-cp", classes, "BatchTally", "stress", "1", "1")
        .directory(root.toFile()).redirectErrorStream(true).start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertNotEquals(0, process.waitFor());
    assertTrue(output.contains("1 wrong"));
    assertTrue(output.contains("opened: 1, closed: 1"));
  }

  @Test
  void printsTheSuppliedLinesAndTotals() throws Exception {
    var bytes = new ByteArrayOutputStream();
    PrintStream previous = System.out;
    try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
      System.setOut(output);
      BatchTally.main(new String[0]);
    } finally {
      System.setOut(previous);
    }
    assertEquals("""
        Shippable cases per line:
          LINE_A: 272569
          LINE_B: 275978
          LINE_C: 273710
        Held cases: 73815 (740 held runs)
        Grand shippable total: 822257
        """.lines().toList(), bytes.toString(StandardCharsets.UTF_8).lines().toList());
  }
}
