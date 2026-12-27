package dev.liamnet.dowel.generator.scanfixture;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RootController {

    @GetMapping("/api/direct")
    public Item direct() {
        return null;
    }
}
