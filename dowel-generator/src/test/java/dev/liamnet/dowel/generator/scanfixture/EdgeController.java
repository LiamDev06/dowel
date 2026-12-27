package dev.liamnet.dowel.generator.scanfixture;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/edge/")
public class EdgeController {

    @GetMapping
    public Item list() {
        return null;
    }

    @GetMapping("/sub")
    public Item sub() {
        return null;
    }
}
