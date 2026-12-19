package example.mdc;

import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class CheckWorker {
    private static final Logger log = LoggerFactory.getLogger(CheckWorker.class);

    @Async("worker")
    public CompletableFuture<String> read() {
        log.info("worker");
        return CompletableFuture.completedFuture(
                Thread.currentThread().getName() + " requestId=" + MDC.get("requestId") + "\n");
    }
}
