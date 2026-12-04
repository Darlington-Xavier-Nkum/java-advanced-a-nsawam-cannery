# Nsawam Cannery nightly tally

Shippable cases are reported by production line. Quality-hold cases are counted separately. The sample data contains 150 shift logs in `data/`.

## Build and operation

Java 21 or later and Maven are required to build and test the project. Commands are run from the project root.

| Operation | Command |
| --- | --- |
| Compile, test and generate the coverage report | `mvn clean verify` |
| Print the nightly report | `java -cp target/classes BatchTally run` |
| Run the stress harness, with 200 runs and 16 workers by default | `java -cp target/classes BatchTally stress` |
| Select run and worker counts | `java -cp target/classes BatchTally stress 20 16` |
| Replace all sample logs and the expected answer in data/ | `java -cp target/classes BatchTally generate` |

The baseline observations, defect analysis and repeated stress results are recorded in [DIAGNOSIS.md](DIAGNOSIS.md).

## Design decisions

Each file is read by one task in a fixed-size worker pool. Line totals, held cases and distinct hold notes are accumulated per file. Completed results are merged by the reporting thread. A shared lock on every record was avoided so that files can be read and counted concurrently. Each held row contributes its case count, while an identical hold note is counted once across files.

The reporting thread waits for each task by calling `Future.get()`. If a task fails, the nightly report is withheld. Directory streams, log readers and the executor are closed through try-with-resources. Readers are counted only after they have been opened or closed successfully.

The supported input tags are declared in `ProductionRun.Kind`. Input tags are matched to enum constants by name. When `REWORK` is added, the exhaustive switch in `Tally.record` must be updated with the rework counting rule before the project can be compiled. The sample generator is kept deterministic so the supplied reference data can be reproduced. The original `BatchTally` launcher is retained for command-line compatibility.

## Additional improvement

An unrecognized run type was previously skipped without a diagnostic. Invalid records are now reported with the file path and row number, and the nightly report is withheld. An unsupported run tag can therefore be located and investigated before an incomplete total is used for shipping.

## Verification

The command-line output, cross-file hold-note deduplication, invalid records, I/O failures, sample regeneration and stress-harness results are checked by JUnit tests. JaCoCo coverage is reported in `target/site/jacoco/index.html` by the Maven verification build.
