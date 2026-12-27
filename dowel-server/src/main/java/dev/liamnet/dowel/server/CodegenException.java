package dev.liamnet.dowel.server;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An exception the client gets a type for. The server answers with its {@code code}, {@code message} and
 * {@code params}, so every field the exception declares is sent to the client.
 */
public interface CodegenException {

    default String code() {
        return CodegenExceptionUtil.formatCode(getClass());
    }

    default Map<String, Object> params() {
        final Map<String, Object> params = new LinkedHashMap<>();
        for (final Field field : CodegenExceptionUtil.listParamFields(getClass())) {
            field.setAccessible(true);
            try {
                params.put(field.getName(), field.get(this));
            } catch (final IllegalAccessException exception) {
                throw new IllegalStateException("Cannot read error param " + field.getName(), exception);
            }
        }

        return params;
    }
}
