package dev.liamnet.dowel.generator.genericfixture;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.checkerframework.checker.nullness.qual.Nullable;

public record PageOf<T>(
        List<T> items,
        @Nullable T highlighted,
        @JsonProperty("next-page") int nextPage) {}
