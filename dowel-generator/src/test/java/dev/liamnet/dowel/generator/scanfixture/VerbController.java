package dev.liamnet.dowel.generator.scanfixture;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/verbs")
public class VerbController {

    @PutMapping("/{id}")
    public Item replace(@RequestBody final Payload payload) {
        return null;
    }

    @DeleteMapping("/{id}")
    public void remove() {
        // no-op
    }

    @PatchMapping
    public ResponseEntity<Item> patch(@RequestBody final Payload payload) {
        return null;
    }
}
