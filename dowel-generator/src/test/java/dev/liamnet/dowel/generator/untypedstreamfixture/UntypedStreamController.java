package dev.liamnet.dowel.generator.untypedstreamfixture;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class UntypedStreamController {

    @GetMapping("/api/untyped")
    public Flux<String> stream() {
        return null;
    }
}
