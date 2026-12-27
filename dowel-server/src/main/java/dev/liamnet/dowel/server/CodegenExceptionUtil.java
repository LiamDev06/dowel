package dev.liamnet.dowel.server;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** How an exception looks to the client, for both the server that sends it and the generator that types it. */
public final class CodegenExceptionUtil {

    private static final String SUFFIX = "Exception";

    private CodegenExceptionUtil() {}

    public static String formatCode(final Class<?> exceptionType) {
        final String className = exceptionType.getSimpleName();
        final String base =
                className.endsWith(SUFFIX) ? className.substring(0, className.length() - SUFFIX.length()) : className;
        return base.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
    }

    public static List<Field> listParamFields(final Class<?> exceptionType) {
        return Arrays.stream(exceptionType.getDeclaredFields())
                .filter(field -> !field.isSynthetic() && !Modifier.isStatic(field.getModifiers()))
                .toList();
    }
}
