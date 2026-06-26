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
