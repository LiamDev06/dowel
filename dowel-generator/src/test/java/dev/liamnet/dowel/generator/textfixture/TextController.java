package dev.liamnet.dowel.generator.textfixture;

import java.util.UUID;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/texts")
public class TextController {

    @PostMapping("/echo")
    public String echo(@RequestBody final String text) {
        return text;
    }

    @GetMapping("/id")
    public UUID readId() {
        return null;
    }

    @GetMapping("/stream")
    public Flux<ServerSentEvent<String>> stream() {
        return null;
    }
}
