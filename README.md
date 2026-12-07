`# NEM12 => meter_readings

Reads a NEM12 interval-meter file and writes SQL `INSERT` statements for the `meter_readings` table of this schema:

```
create table meter_readings (
  id uuid default gen_random_uuid() not null,
  "nmi" varchar(10) not null,
  "timestamp" timestamp not null,
  "consumption" numeric not null,
  constraint meter_readings_pk primary key (id),
  constraint meter_readings_unique_consumption unique ("nmi", "timestamp")
);
```

## Schema note

`meter_readings` is unique on `(nmi, timestamp)` with no suffix column. In NEM12,
1 NMI can carry several data streams, e.g. `E1`, `E2`, `B1`, each appearing as its
own `200` block over the same period. Two streams for one NMI therefore cannot
both be stored; one overwrites the other.

The included sample (src/test/resources/sample.csv) avoids this by having only one suffix per NMI, but a complete file
with multiple NMI suffixes for a single NMI would collide. This is an accepted constraint, but consider adding
a suffix column into the target table or clarifying if
upstream data would ever break this invariant/assumption.

## Running

```
sbt "run <input.csv> <output.sql>"
sbt test
```

For example:

```
sbt "run src/test/resources/sample.csv out.sql"
```

SQL goes to the output file, while errors and run summary are printed to stderr.

The first line is checked for a 100 record indicating NEM12. If it is not, the program exits without writing anything.

As the program is built with a huge file size in mind, only the first 20 parse errors are printed. The summary still
prints a count of total errors.

### Exit codes and meanings

- 0 - parsed cleanly
- 1 - finished, but some lines were skipped
- 2 - empty file or not a NEM12 file

## Handling large files

The program reads each line lazily, and the biggest memory use would be when a 300 record with 5-min intervals fans
out, so the program's memory use is bounded even when handling large files.

`LargeFileSuite` demonstrates this. It generates a **~300 MB file — 1,000,003 lines, 48 million readings** — and runs it
through a forked JVM capped at **`-Xmx256m`** (`Test / fork := true` in `build.sbt`). Held in memory those readings
would need roughly 6.7 GB, much more than the available heap.

## NEM12 Format

NEM12 format used here references v2.5 of
the [NEM12 & NEM13 METER DATA FILE FORMAT SPECIFICATION](https://www.aemo.com.au/-/media/files/electricity/nem/retail_and_metering/market_settlement_and_transfer_solutions/2022/mdff-specification-nem12-nem13-v25.pdf?la=en)
prepared by AEMO
Markets.

## Assumptions

**Interval length is derived from the `200` record.** A `300` holds
`1440 / intervalLength` values, and cannot be parsed without the interval length field from a preceding `200`
record. A `300` with no preceding `200` returns an error.

**Duplicate keys resolve to the last value.** Output returns
`ON CONFLICT ("nmi", "timestamp") DO UPDATE`. The spec requires 300 records to be in sequential order within a file, so
if there are duplicates (a later file applying corrections or a file applied twice), rerunning the SQL statements is
safe and idempotent.

**Malformed lines are skipped and reported, not fatal.** One bad row in a
multi-gigabyte file should not discard the other several million. The exception
is a malformed `200`, which clears the current context, as carrying the
previous meter's NMI forward would attribute the next `300`'s readings to the
wrong meter. This means all `300` records following a malformed `200` would also fail.

## Tests

| suite                     | covers                                                                                                                                        |
|---------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------|
| `MainSuite`               | end-to-end testing on the provided sample, and also error recovery and context clearing                                                       |
| `ParserSuite`             | tests record parsing - the interval whitelist, exact field counts, optional fields, negative values, malformed input across every record type |
| `MeterReadingFanOutSuite` | tests fan-out invariants across 5/15/30-min intervals                                                                                         |
| `PostgresRendererSuite`   | tests generated SQL against expected SQL statement                                                                                            |
| `SqlFileWriterSuite`      | tests output survives past the write buffer                                                                                                   |
| `LargeFileSuite`          | tests large input file (48 million readings, ~300MB) against a 256 MB heap                                                                    |

```
sbt test
```

## Known gaps

**No truncation check.** The program does not verify that the input ends with a `900` record, so an incomplete NEM12
file is accepted and parsed without any errors.

**All errors are treated the same.** They're plain strings with no error-handling to mark ones that are fatal, except
the non-NEM12 file check is handled separately at the entry point rather than through the error channel.`