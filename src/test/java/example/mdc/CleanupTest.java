package example.mdc;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.junit.jupiter.api.Assertions.*;

class CleanupTest {
    private ConfigurableApplicationContext app;
    private HttpClient client;
    private ExecutorService pool;
    private String base;

    @BeforeEach
    void start() {
        app = SpringApplication.run(Demo.class, "--server.port=0");
        client = HttpClient.newHttpClient();
        pool = app.getBean(ExecutorService.class);
        base = "http://127.0.0.1:" + app.getEnvironment().getRequiredProperty("local.server.port");
    }

    @AfterEach
    void stop() {
        client.close();
        app.close();
    }

    @Test
    void repliesLookRight() throws Exception {
        assertEquals("worker-1 requestId=demo-17", get("/check?tagged=true"));
        assertEquals("worker-1 requestId=null", get("/check"));
    }

    @Test
    void workerIsCleanBetweenRequests() throws Exception {
        Sample start = probe();
        assertNull(start.id());
        assertEquals("worker-1 requestId=demo-17", get("/check?tagged=true"));
        Sample gap = probe();
        assertEquals("worker-1 requestId=null", get("/check"));
        Sample end = probe();

        assertSame(start.thread(), gap.thread());
        assertSame(gap.thread(), end.thread());
        System.out.println("same worker, between requests: " + gap.id());
        assertNull(gap.id(), "MDC left behind by the tagged task");
        assertNull(end.id());
    }

    private record Sample(Thread thread, String id) {}

    private Sample probe() throws Exception {
        return pool.submit(() -> new Sample(Thread.currentThread(), MDC.get("requestId")))
                .get(5, TimeUnit.SECONDS);
    }

    private String get(String path) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(10)).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return response.body().strip();
    }
}
