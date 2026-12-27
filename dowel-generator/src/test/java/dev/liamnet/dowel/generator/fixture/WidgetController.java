package dev.liamnet.dowel.generator.fixture;

import dev.liamnet.dowel.server.CodegenIgnore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/widgets")
public class WidgetController {

    @GetMapping
    public WidgetResponse list() {
        return null;
    }

    @PostMapping
    public WidgetResponse create(@RequestBody final CreateWidgetRequest request) {
        return null;
    }

    @CodegenIgnore
    @GetMapping("/secret")
    public WidgetResponse secret() {
        return null;
    }
}
