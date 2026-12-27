package dev.liamnet.dowel.generator.constantfixture;

import dev.liamnet.dowel.server.DowelConstant;

public final class SharedValues {

    @DowelConstant("WIDGET_KIND")
    public static final String KIND = "gizmo";

    @DowelConstant
    public static final int MAX_PAGE_SIZE = 50;

    @DowelConstant
    public static final boolean FEATURE_FLAG = true;

    @DowelConstant
    public static final char PATH_SEPARATOR = '/';

    public static final String NOT_EXPORTED = "internal";

    private SharedValues() {}
}
