package example.mdc;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class Demo {
    public static void main(String[] args) {
        SpringApplication.run(Demo.class, args);
    }

    @Bean(destroyMethod = "close")
    ExecutorService pool() {
        return Executors.newSingleThreadExecutor(Thread.ofPlatform().name("worker-1").factory());
    }

    @Bean
    TaskExecutorAdapter worker(ExecutorService pool,
                               @Value("${demo.propagate:true}") boolean propagate) {
        var adapter = new TaskExecutorAdapter(pool);
        if (propagate) {
            adapter.setTaskDecorator(new RequestIdDecorator());
        }
        return adapter;
    }
}
