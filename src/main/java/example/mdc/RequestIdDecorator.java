package example.mdc;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

final class RequestIdDecorator implements TaskDecorator {
    @Override
    public Runnable decorate(Runnable task) {
        String submitted = MDC.get("requestId");
        return () -> {
            String previous = MDC.get("requestId");
            try {
                install(submitted);
                task.run();
            } finally {
                install(previous);
            }
        };
    }

    static void install(String id) {
        if (id == null) {
            MDC.remove("requestId");
        } else {
            MDC.put("requestId", id);
        }
    }
}
