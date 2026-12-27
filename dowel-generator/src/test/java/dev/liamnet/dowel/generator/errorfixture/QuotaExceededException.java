package dev.liamnet.dowel.generator.errorfixture;

import dev.liamnet.dowel.server.CodegenException;
import lombok.Getter;

@Getter
public final class QuotaExceededException extends RuntimeException implements CodegenException {

    private final int limit;
    private final int attempted;

    public QuotaExceededException(final int limit, final int attempted) {
        super("Quota exceeded");
        this.limit = limit;
        this.attempted = attempted;
    }
}
