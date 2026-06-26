# javamm — Java Memory Model

Read [Matching C#'s volatile semantics with VarHandle](https://brunocalza.me/microblog/2026/06/26/matching-csharp-volatile-semantics-with-varhandle.html)

## Requirements

- JDK 25+ (the root module targets Java 26; the `jcstress` module targets 21).
- Maven 3.9+.

## Running

### jcstress

```bash
cd jcstress
mvn clean package                                   # builds target/jcstress.jar
java -jar target/jcstress.jar -t StoreBuffering -m quick
```

Useful flags:

- `-t StoreBuffering.Plain` — run a single variant.
- `-m quick` | `-m default` | `-m tough` — increasing thoroughness (and runtime).
- `-v` — print per-variant tables even when nothing is "interesting".
- `-l` — list available tests.
- HTML report is written to `jcstress/results/index.html`.

### StoreBuffering results

`-m quick`, counts summed across forks; exact numbers vary per run and per CPU.
The interesting outcome is `0, 0` (both reads stale — violates sequential consistency):

| Variant  |     `0, 0` |      `0, 1` |      `1, 0` |  `1, 1` | `0,0` verdict          |
|----------|-----------:|------------:|------------:|--------:|------------------------|
| Plain    | 10,689,870 | 269,116,842 | 121,776,634 |     260 | ACCEPTABLE_INTERESTING |
| AcqRel   |  9,383,746 | 218,844,266 | 116,334,950 |  65,882 | ACCEPTABLE_INTERESTING |
| Volatile |    **0**   | 173,087,216 |  74,618,180 | 517,792 | FORBIDDEN              |

`Plain` and `AcqRel` produce `r1 = r2 = 0` millions of times; `Volatile` produces
it zero times.

### MessagePassing results

The mirror image of store buffering — the publication idiom, where plain and
acquire/release **differ**. A producer publishes a payload behind a guard:

```
int data, flag;        // both start at 0

// producer            // consumer
data = 1;              r1 = flag;     // read guard first
flag = 1;              r2 = data;     // then payload
```

Run: `java -jar target/jcstress.jar -t MessagePassing -m quick`

The bad outcome is `1, 0` — the consumer saw the guard published (`flag == 1`) but
a stale payload (`data == 0`):

| Variant  |      `0, 0` |  `0, 1` | `1, 0` (bad) |      `1, 1` | `1,0` verdict                     |
|----------|------------:|--------:|-------------:|------------:|-----------------------------------|
| Plain    |  14,804,668 |  42,286 |    **6,410** | 399,332,668 | ACCEPTABLE_INTERESTING — observed |
| AcqRel   |  36,308,514 |  76,040 |        **0** | 391,123,666 | FORBIDDEN — safe                  |
| Volatile | 108,338,698 |  18,772 |        **0** | 271,831,446 | FORBIDDEN — safe                  |

Only `Plain` leaks a stale payload. `AcqRel` and `Volatile` forbid it.



