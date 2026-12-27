package dev.liamnet.dowel.generator.enumerrorfixture;

import dev.liamnet.dowel.generator.fixture.Status;
import dev.liamnet.dowel.server.DowelException;
import lombok.Getter;

@Getter
public final class WidgetInactiveException extends RuntimeException implements DowelException {

    private final Status status;

    public WidgetInactiveException(final Status status) {
        super("Widget is inactive");
        this.status = status;
    }
}
