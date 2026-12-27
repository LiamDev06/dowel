package dev.liamnet.dowel.generator.fixture;

import dev.liamnet.dowel.server.DowelIgnore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@DowelIgnore
@RestController
@RequestMapping("/api/hidden")
public class HiddenController {

    @GetMapping
    public WidgetResponse hidden() {
        return null;
    }
}
