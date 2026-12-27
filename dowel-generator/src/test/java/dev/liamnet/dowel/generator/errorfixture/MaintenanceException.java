package dev.liamnet.dowel.generator.errorfixture;

import dev.liamnet.dowel.server.DowelException;

public final class MaintenanceException extends RuntimeException implements DowelException {

    public MaintenanceException() {
        super("Down for maintenance");
    }
}
