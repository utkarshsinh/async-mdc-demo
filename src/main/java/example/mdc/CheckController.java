package example.mdc;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CheckController {
    private static final Logger log = LoggerFactory.getLogger(CheckController.class);
    private final CheckWorker worker;

    CheckController(CheckWorker worker) {
        this.worker = worker;
    }

    @GetMapping("/check")
    String check(@RequestParam(name = "tagged", defaultValue = "false") boolean tagged)
            throws Exception {
        String previous = MDC.get("requestId");
        try {
            RequestIdDecorator.install(tagged ? "demo-17" : null);
            log.info("controller");
            // Wait only so each demo response shows the actual worker observation.
            return worker.read().get(5, TimeUnit.SECONDS);
        } finally {
            RequestIdDecorator.install(previous);
        }
    }
}
