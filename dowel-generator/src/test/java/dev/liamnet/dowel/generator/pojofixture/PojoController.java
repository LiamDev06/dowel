package dev.liamnet.dowel.generator.pojofixture;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pojos")
public class PojoController {

    @GetMapping("/getter")
    public GetterPojo getter() {
        return null;
    }

    @GetMapping("/data")
    public DataPojo data() {
        return null;
    }

    @GetMapping("/plain")
    public PlainPojo plain() {
        return null;
    }

    @PostMapping("/annotated")
    public AnnotatedPojo annotated(@RequestBody final GetterPojo body) {
        return null;
    }
}
