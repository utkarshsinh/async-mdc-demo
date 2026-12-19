# What does a worker keep between two @Async calls?

This local Spring Boot example has one endpoint, one worker and one synthetic MDC key. It listens on 127.0.0.1. Run the commands in the directory containing `pom.xml` with JDK 21 and Maven 3.9.x. The first build needs Maven Central. The script also needs a POSIX shell and `mktemp`, as supplied on macOS and Linux.

## Run the comparison

```sh
sh verify-leak.sh
```

The script runs `mvn -q test`, copies the project sources under `target/no-cleanup.*` and comments out just `install(previous);` in the copy's `RequestIdDecorator.java`. It expects exactly one failing test in that copy and checks its failure message. It never modifies the original Java files. A successful comparison ends with these lines, followed by the temporary path.

```text
Fixed decorator: both tests passed.
Without cleanup: repliesLookRight passed.
Without cleanup: workerIsCleanBetweenRequests caught demo-17 instead of null.
```

For the fixed code alone, run `mvn test`. Without a POSIX shell, make a separate copy of `pom.xml` and `src`, delete only the restoration statement in the decorator in that copy, and run `mvn test` there. Expect one failure out of two. An infrastructure error or compilation failure does not count. See `target/surefire-reports/example.mdc.CleanupTest.txt` inside each build.

## See the actual logs

Start the application with propagation disabled. Wait for `Started Demo`.

```sh
mvn spring-boot:run -Dspring-boot.run.arguments=--demo.propagate=false
```

Run these in another terminal.

```sh
curl -fsS 'http://127.0.0.1:8080/check?tagged=true'
curl -fsS 'http://127.0.0.1:8080/check'
```

Use Ctrl+C in the server terminal and restart with the default fix.

```sh
mvn spring-boot:run
```

Repeat both requests. Stop the server with Ctrl+C. These were the HTTP bodies in the local run.

| Configuration | Tagged | Untagged |
| --- | --- | --- |
| No decorator | `worker-1 requestId=null` | `worker-1 requestId=null` |
| Fixed | `worker-1 requestId=demo-17` | `worker-1 requestId=null` |
| Missing exit restore, tested via JUnit | `worker-1 requestId=demo-17` | `worker-1 requestId=null` |

## What the tests measure

Both tests use live HTTP on ephemeral ports. Each starts a fresh app. The controller waits up to five seconds for its separate `@Async("worker")` bean so the response contains the worker's actual observation. The wait and single-thread pool are teaching choices.

`repliesLookRight` asserts both response bodies. `workerIsCleanBetweenRequests` adds three read-only samples directly on the underlying JDK executor. The Spring adapter decorates application work only. Every sample records the current Thread and the actual MDC value. Identity comparisons bracket both requests. One worker guarantees the middle sample executes after the first wrapper returns, even if the HTTP response was ready a little earlier.

The test checks the initially empty worker for this key. Don't expose the raw pool as an alternate application submission path or assume every Spring executor has an undecorated delegate. Logging uses `%X{requestId:-null}` to display a missing value. Neither the controller nor the worker accepts arbitrary ID text.

Tested with OpenJDK 21.0.13.1, Maven 3.9.11, Spring Boot 4.2.1, Spring Framework 7.1.1, SLF4J 2.0.20, Logback 1.6.8 and JUnit Jupiter 6.1.3. See [Spring task execution](https://docs.spring.io/spring-framework/reference/integration/scheduling.html), [TaskExecutorAdapter](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/core/task/support/TaskExecutorAdapter.html) and [Logback MDC](https://logback.qos.ch/manual/mdc.html).
