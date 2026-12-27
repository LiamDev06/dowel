package dev.liamnet.dowel.generator.enumerrorfixture;

import dev.liamnet.dowel.generator.fixture.Status;
import dev.liamnet.dowel.server.CodegenException;
import lombok.Getter;

@Getter
public final class WidgetInactiveException extends RuntimeException implements CodegenException {

    private final Status status;

    public WidgetInactiveException(final Status status) {
        super("Widget is inactive");
        this.status = status;
    }
}
