# Baseline observations

The supplied sample data was processed with the original stress harness. The starter was compiled with `javac --release 21` and executed on OpenJDK 25.0.5. Each trial was run in a separate JVM.

| Harness arguments | Wrong runs | Runs with a crashed worker | Correct runs | Readers opened | Readers closed |
| --- | ---: | ---: | ---: | ---: | ---: |
| `stress 20 1` | 0 | 0 | 20 | 3,000 | 0 |
| `stress 20 16` | 20 | 12 | 0 | 3,000 | 0 |
| `stress 20 16` | 20 | 14 | 0 | 3,000 | 0 |

Incorrect totals were observed only under concurrent load in these trials. In one run, 542,934 shippable cases were reported against an expected 822,257, even though no worker crash was recorded. Worker crashes were intermittent. The reader imbalance was reproduced in every trial, including the single-worker trial.

## Causes and business risk

1. **An incorrect shipping report could be accepted as complete.** Each line total was read from a shared `HashMap`, increased, and written back. If two workers read the same starting value, one addition could be overwritten. Concurrent structural changes to the map were also unsafe. Updates to the held-case counter could be lost in the same way. This posed the greatest risk to the cannery. A shipment could be planned from an incorrect total without any crash to prompt a recount.
2. **Hold notes and entire portions of shifts could be lost.** A shared `ArrayList` was scanned for a matching note before each insertion. Concurrent checks could both accept the same note, concurrent writes could be lost, and iteration could be interrupted by another worker modifying the list. After a worker exception, the rest of its file was skipped. Tasks were submitted with `execute`, so worker failures were never delivered to the reporting thread. I/O errors were printed and processing was treated as complete. The status returned by the one-minute wait was also ignored, allowing a report to be assembled while tasks were still active. Worker crashes were counted by the harness. Their causes and any timeouts were not recorded.
3. **Repeated jobs could exhaust file descriptors.** A reader was opened for each file and was never explicitly closed. The imbalance was reproduced even with one worker. The point at which an open operation might fail depends on descriptor limits and runtime cleanup. An operating-system exhaustion error was not observed in these trials.

## Verification after the concurrency correction

The original trials were repeated with the same sample files and the aggregate checks in place at that revision. A further 200 runs were completed with 16 workers. Each trial was run in a separate JVM.

| Harness arguments | Wrong runs | Runs with a crashed worker | Correct runs | Readers opened | Readers closed |
| --- | ---: | ---: | ---: | ---: | ---: |
| `stress 20 1` | 0 | 0 | 20 | 3,000 | 3,000 |
| `stress 20 16` | 0 | 0 | 20 | 3,000 | 3,000 |
| `stress 20 16` | 0 | 0 | 20 | 3,000 | 3,000 |
| `stress 200 16` | 0 | 0 | 200 | 30,000 | 30,000 |

The expected 822,257 shippable cases, 73,815 held cases and 740 distinct hold notes were reported. Standard cases were also summed independently by line from the sample logs. Totals of 272,569 for LINE_A, 275,978 for LINE_B and 273,710 for LINE_C were confirmed.

## Per-line verification

The initial observations were committed in `34eee56`. The causal analysis and business-risk ranking were added in `d59b120`, after the tally was corrected.

At revision `79b68ff`, the grand total, held count and note count were checked by the harness. In a copy of the sample, the production-line field in `LINE_A_shift01.log` was changed from LINE_A to LINE_B. The 5,169 shippable cases in that file were assigned to the wrong line, yet the run was reported as correct. A separate aggregate mismatch was reported as wrong with exit status zero.

With per-line verification enabled, the relabeled fixture was reported as wrong and the process exited with status 1. LINE_A was reported at 267,400 against an expected 272,569, and LINE_B at 281,147 against 275,978. The grand total was still 822,257. On the supplied fixture, all 200 runs with 16 workers passed the expanded comparison. All 30,000 readers were closed.
