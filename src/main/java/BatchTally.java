import com.amalitech.training.cannery.CanneryJob;
import java.nio.file.Path;

/** Command-line entry point for the nightly production tally. */
public final class BatchTally {
  private BatchTally() {}

  public static void main(String[] args) throws Exception {
    new CanneryJob(Path.of(System.getProperty("cannery.data", "data"))).run(args);
  }
}
