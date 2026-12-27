package dev.liamnet.dowel.generator.streamfixture;

import java.util.UUID;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/counters")
public class CounterController {

    @GetMapping("/{counterId}")
    public Counter get(@PathVariable final UUID counterId) {
        return null;
    }

    @GetMapping("/{counterId}/stream")
    public Flux<ServerSentEvent<Counter>> stream(@PathVariable final UUID counterId) {
        return null;
    }
}
