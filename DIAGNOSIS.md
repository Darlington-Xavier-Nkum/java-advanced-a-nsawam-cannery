# Baseline observations

The supplied sample data was processed with the original stress harness. The starter was compiled with `javac --release 21` and executed on OpenJDK 25.0.5. Each row was measured in a separate JVM.

| Harness arguments | Wrong runs | Runs with a crashed worker | Correct runs | Readers opened | Readers closed |
| --- | ---: | ---: | ---: | ---: | ---: |
| `stress 20 1` | 0 | 0 | 20 | 3,000 | 0 |
| `stress 20 16` | 20 | 12 | 0 | 3,000 | 0 |
| `stress 20 16` | 20 | 14 | 0 | 3,000 | 0 |

Incorrect totals were observed only under concurrent load in these trials. In one run, 542,934 shippable cases were reported against an expected 822,257, even though no worker crash was recorded. Worker crashes were intermittent. The reader imbalance was reproduced in every trial, including the single-worker trial.
