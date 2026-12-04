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
  void exitsWithFailureStatusForAnIncorrectStressRun(String row, @TempDir Path root)
      throws Exception {
    Path data = Files.createDirectory(root.resolve("data"));
    Files.writeString(data.resolve("one.log"), row);
    Files.writeString(data.resolve("EXPECTED.txt"), "7,0,0\nA,7\n");
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classes = Path.of(BatchTally.class.getProtectionDomain().getCodeSource()
        .getLocation().toURI()).toString();
    Process process = new ProcessBuilder(java, "-Dcannery.data=" + data, "-cp", classes, "BatchTally", "stress",
        "1", "1").directory(root.toFile()).redirectErrorStream(true).start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertNotEquals(0, process.waitFor());
    assertTrue(output.contains("1 wrong"));
    assertTrue(output.contains("opened: 1, closed: 1"));
  }

  @Test
  void printsConfiguredLineTotalsFromATemporaryDirectory(@TempDir Path root) throws Exception {
    Path data = Files.createDirectory(root.resolve("data"));
    Files.writeString(data.resolve("one.log"), "B,1,STANDARD,7\nA,2,QUALITY_HOLD,5");
    String previousData = System.getProperty("cannery.data");
    var bytes = new ByteArrayOutputStream();
    PrintStream previousOutput = System.out;
    try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
      System.setProperty("cannery.data", data.toString());
      System.setOut(output);
      BatchTally.main(new String[] {"run", "1"});
    } finally {
      System.setOut(previousOutput);
      if (previousData == null) {
        System.clearProperty("cannery.data");
      } else {
        System.setProperty("cannery.data", previousData);
      }
    }
    assertEquals("""
        Shippable cases per line:
          B: 7
        Held cases: 5 (1 held runs)
        Grand shippable total: 7
        """.lines().toList(), bytes.toString(StandardCharsets.UTF_8).lines().toList());
  }
}
