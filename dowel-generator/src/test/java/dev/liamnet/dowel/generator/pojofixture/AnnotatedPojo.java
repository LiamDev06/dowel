package dev.liamnet.dowel.generator.pojofixture;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.checkerframework.checker.nullness.qual.Nullable;

@AllArgsConstructor
@Getter
public class AnnotatedPojo {

    @JsonProperty("display_name")
    private final String displayName;

    private final @Nullable String note;
}
