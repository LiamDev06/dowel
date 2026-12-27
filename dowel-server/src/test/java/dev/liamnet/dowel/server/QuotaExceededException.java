package dev.liamnet.dowel.server;

public final class QuotaExceededException extends RuntimeException implements CodegenException {

    private static final long serialVersionUID = 1L;

    private final int limit;

    public QuotaExceededException(final int limit) {
        super("Quota exceeded");
        this.limit = limit;
    }

    public int getLimit() {
        return limit;
    }
}
