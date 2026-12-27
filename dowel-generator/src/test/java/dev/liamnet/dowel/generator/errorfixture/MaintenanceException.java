package dev.liamnet.dowel.generator.errorfixture;

import dev.liamnet.dowel.server.CodegenException;

public final class MaintenanceException extends RuntimeException implements CodegenException {

    public MaintenanceException() {
        super("Down for maintenance");
    }
}
