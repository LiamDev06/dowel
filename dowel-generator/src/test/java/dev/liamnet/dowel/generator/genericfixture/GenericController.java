package dev.liamnet.dowel.generator.genericfixture;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/generics")
public class GenericController {

    @GetMapping("/items")
    public ResponseEntity<PageOf<Item>> items() {
        return null;
    }

    @GetMapping("/names")
    public PageOf<String> names() {
        return null;
    }

    @GetMapping("/unbounded")
    public PageOf<?> unbounded() {
        return null;
    }

    @GetMapping("/wildcard")
    public List<? extends Item> wildcard() {
        return List.of();
    }

    @GetMapping("/envelope")
    public ItemEnvelope envelope() {
        return null;
    }

    @GetMapping("/page-envelope")
    public PageEnvelope<Item> pageEnvelope() {
        return null;
    }
}
