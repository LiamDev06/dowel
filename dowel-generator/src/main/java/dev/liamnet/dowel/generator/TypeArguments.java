package dev.liamnet.dowel.generator;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What the type variables in a class stand for. Its own stand for themselves, and those of what it extends for what it
 * fills in: in {@code NotePage extends PageOf<Note>}, {@code T} is {@code Note}.
 */
public record TypeArguments(Map<TypeVariable<?>, Type> argumentsByVariable) {

    public static final TypeArguments NONE = new TypeArguments(Map.of());

    public static TypeArguments ofClass(final Class<?> clazz) {
        final Map<TypeVariable<?>, Type> argumentsByVariable = new HashMap<>();
        for (final TypeVariable<?> variable : clazz.getTypeParameters()) {
            argumentsByVariable.put(variable, variable);
        }

        addSupertypeArguments(clazz, argumentsByVariable);
        return new TypeArguments(argumentsByVariable);
    }

    public Optional<Type> findArgument(final TypeVariable<?> variable) {
        return Optional.ofNullable(argumentsByVariable.get(variable));
    }

    private static void addSupertypeArguments(
            final Class<?> clazz, final Map<TypeVariable<?>, Type> argumentsByVariable) {
        final List<Type> supertypes = Stream.concat(
                        Stream.ofNullable(clazz.getGenericSuperclass()), Arrays.stream(clazz.getGenericInterfaces()))
                .toList();
        for (final Type supertype : supertypes) {
            if (supertype instanceof ParameterizedType parameterized) {
                final Class<?> raw = (Class<?>) parameterized.getRawType();
                final TypeVariable<?>[] variables = raw.getTypeParameters();
                final Type[] arguments = parameterized.getActualTypeArguments();
                for (int i = 0; i < variables.length; i++) {
                    argumentsByVariable.put(variables[i], arguments[i]);
                }

                addSupertypeArguments(raw, argumentsByVariable);
            } else if (supertype instanceof Class<?> raw) {
                addSupertypeArguments(raw, argumentsByVariable);
            }
        }
    }
}
