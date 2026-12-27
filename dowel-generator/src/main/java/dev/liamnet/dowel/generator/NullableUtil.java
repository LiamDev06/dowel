package dev.liamnet.dowel.generator;

import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;

public final class NullableUtil {

    private static final String NULLABLE = "Nullable";

    private NullableUtil() {}

    public static boolean isNullable(final BeanPropertyDefinition property) {
        return Stream.of(property.getGetter(), property.getField())
                .filter(Objects::nonNull)
                .map(AnnotatedMember::getMember)
                .anyMatch(NullableUtil::hasNullable);
    }

    private static boolean hasNullable(final Member member) {
        return switch (member) {
            case Method method -> isAnnotatedNullable(method) || isAnnotatedNullable(method.getAnnotatedReturnType());
            case Field field -> isAnnotatedNullable(field) || isAnnotatedNullable(field.getAnnotatedType());
            case null, default -> false;
        };
    }

    private static boolean isAnnotatedNullable(final AnnotatedElement element) {
        return Arrays.stream(element.getAnnotations())
                .anyMatch(annotation ->
                        NULLABLE.equals(annotation.annotationType().getSimpleName()));
    }
}
