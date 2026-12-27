package dev.liamnet.dowel.generator.fixture;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.checkerframework.checker.nullness.qual.Nullable;

public record WidgetResponse(
        UUID id,
        String name,
        int quantity,
        boolean active,
        List<String> tags,
        Optional<String> nickname,
        Map<String, Integer> scores,
        Instant createdAt,
        Status status,
        Address address,
        @Nullable String note) {}
