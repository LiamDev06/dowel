package dev.liamnet.dowel.generator.errorfixture;

import dev.liamnet.dowel.server.CodegenException;
import java.util.UUID;
import lombok.Getter;

@Getter
public final class WidgetNotFoundException extends RuntimeException implements CodegenException {

    private final UUID widgetId;

    public WidgetNotFoundException(final UUID widgetId) {
        super("Widget not found");
        this.widgetId = widgetId;
    }
}
