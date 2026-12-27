package dev.liamnet.dowel.generator.fixture;

import dev.liamnet.dowel.server.CodegenIgnore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@CodegenIgnore
@RestController
@RequestMapping("/api/hidden")
public class HiddenController {

    @GetMapping
    public WidgetResponse hidden() {
        return null;
    }
}
