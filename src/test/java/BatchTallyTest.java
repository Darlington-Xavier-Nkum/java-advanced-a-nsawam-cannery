import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class BatchTallyTest {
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
        """, bytes.toString(StandardCharsets.UTF_8));
  }
}
