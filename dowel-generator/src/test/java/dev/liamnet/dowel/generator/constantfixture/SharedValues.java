package dev.liamnet.dowel.generator.constantfixture;

import dev.liamnet.dowel.server.CodegenConstant;

public final class SharedValues {

    @CodegenConstant("WIDGET_KIND")
    public static final String KIND = "gizmo";

    @CodegenConstant
    public static final int MAX_PAGE_SIZE = 50;

    @CodegenConstant
    public static final boolean FEATURE_FLAG = true;

    @CodegenConstant
    public static final char PATH_SEPARATOR = '/';

    public static final String NOT_EXPORTED = "internal";

    private SharedValues() {}
}
