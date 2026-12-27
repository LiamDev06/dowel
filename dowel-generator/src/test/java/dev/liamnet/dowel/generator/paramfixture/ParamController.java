package dev.liamnet.dowel.generator.paramfixture;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/things")
public class ParamController {

    @GetMapping("/{id}")
    public Thing get(@PathVariable final String id) {
        return null;
    }

    @GetMapping("/by-code/{code}")
    public Thing byCode(@PathVariable("code") final String widgetCode) {
        return null;
    }

    @GetMapping
    public Thing search(@RequestParam final String query, @RequestParam(required = false) final Integer limit) {
        return null;
    }

    @GetMapping("/by-label/{label:[a-z]{3}}/{number:\\d+}")
    public Thing byLabel(
            @PathVariable final String label,
            @PathVariable final int number,
            @RequestParam("sort-by") final String sortKey) {
        return null;
    }

    @GetMapping("/by-tags")
    public Thing byTags(@RequestParam final List<String> tags, @RequestParam(defaultValue = "20") final int limit) {
        return null;
    }

    @GetMapping("/recent")
    public Thing recent(@RequestParam(required = false) final Integer limit) {
        return null;
    }

    @PostMapping("/{id}/tags")
    public Thing addTag(@PathVariable final String id, @RequestParam final String tag, @RequestBody final Thing body) {
        return null;
    }

    @PostMapping(path = "/upload")
    public Thing upload(@RequestPart final String name, @RequestPart("archive") final MultipartFile projectArchive) {
        return null;
    }

    @PutMapping("/{id}")
    public Thing replace(@PathVariable final String id, @RequestBody final Thing thing) {
        return thing;
    }
}
