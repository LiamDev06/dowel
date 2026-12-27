package dev.liamnet.dowel.generator;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public final class TypeMapper {

    private static final String JAVA_TIME_PREFIX = "java.time.";
    private static final String MULTIPART_FILE = "org.springframework.web.multipart.MultipartFile";
    private static final String UNKNOWN = "unknown";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Map<String, String> types = new LinkedHashMap<>();
    private final Map<String, List<String>> enumValues = new LinkedHashMap<>();
    private final Map<String, Class<?>> exportedClasses = new HashMap<>();

    public Map<String, String> getNamedTypes() {
        return types;
    }

    public Map<String, List<String>> getEnumValues() {
        return enumValues;
    }

    public String toTypeScript(final Type type) {
        return toTypeScript(type, TypeArguments.NONE);
    }

    private String toTypeScript(final Type type, final TypeArguments typeArguments) {
        return switch (type) {
            case ParameterizedType parameterizedType -> mapParameterizedType(parameterizedType, typeArguments);
            case TypeVariable<?> variable -> mapTypeVariable(variable, typeArguments);
            case WildcardType wildcard -> toTypeScript(wildcard.getUpperBounds()[0], typeArguments);
            case GenericArrayType array -> toTypeScript(array.getGenericComponentType(), typeArguments) + "[]";
            case Class<?> clazz ->
                mapGenericClass(clazz, Collections.nCopies(clazz.getTypeParameters().length, UNKNOWN));
            case null, default -> UNKNOWN;
        };
    }

    private String mapParameterizedType(final ParameterizedType type, final TypeArguments typeArguments) {
        final Class<?> raw = (Class<?>) type.getRawType();
        final Type[] args = type.getActualTypeArguments();

        if (Optional.class.isAssignableFrom(raw)) {
            return toTypeScript(args[0], typeArguments) + " | null";
        }

        if (Collection.class.isAssignableFrom(raw)) {
            return toTypeScript(args[0], typeArguments) + "[]";
        }

        if (Map.class.isAssignableFrom(raw)) {
            return "Record<" + toTypeScript(args[0], typeArguments) + ", " + toTypeScript(args[1], typeArguments) + ">";
        }

        return mapGenericClass(
                raw,
                Arrays.stream(args)
                        .map(argument -> toTypeScript(argument, typeArguments))
                        .toList());
    }

    private String mapTypeVariable(final TypeVariable<?> variable, final TypeArguments typeArguments) {
        final Optional<Type> argument = typeArguments.findArgument(variable);
        if (argument.isEmpty()) {
            return UNKNOWN;
        }

        return argument.get().equals(variable) ? variable.getName() : toTypeScript(argument.get(), typeArguments);
    }

    private String mapGenericClass(final Class<?> clazz, final List<String> renderedArguments) {
        final String name = mapClass(clazz);
        return renderedArguments.isEmpty() || !exportedClasses.containsKey(name)
                ? name
                : name + "<" + String.join(", ", renderedArguments) + ">";
    }

    private String mapClass(final Class<?> clazz) {
        if (clazz == void.class || clazz == Void.class) {
            return "void";
        }

        if (isStringLike(clazz)) {
            return "string";
        }

        if (clazz == boolean.class || clazz == Boolean.class) {
            return "boolean";
        }

        if (clazz.getName().startsWith(JAVA_TIME_PREFIX)) {
            return "string";
        }

        if (MULTIPART_FILE.equals(clazz.getName())) {
            return "Blob";
        }

        if (Number.class.isAssignableFrom(clazz) || clazz.isPrimitive()) {
            return "number";
        }

        if (clazz.isArray()) {
            return toTypeScript(clazz.getComponentType()) + "[]";
        }

        return clazz.isEnum() ? mapEnum(clazz) : mapStructuredType(clazz);
    }

    private static boolean isStringLike(final Class<?> clazz) {
        return clazz == String.class || clazz == CharSequence.class || clazz == UUID.class || clazz == char.class;
    }

    private String mapEnum(final Class<?> clazz) {
        final String name = clazz.getSimpleName();
        if (isExported(clazz)) {
            return name;
        }

        exportedClasses.put(name, clazz);
        enumValues.put(
                name,
                Arrays.stream(clazz.getEnumConstants())
                        .map(constant -> ((Enum<?>) constant).name())
                        .toList());
        return name;
    }

    private String mapStructuredType(final Class<?> clazz) {
        final String name = clazz.getSimpleName();
        if (isExported(clazz)) {
            return name;
        }

        final JavaType javaType = MAPPER.constructType(clazz);
        final BeanDescription description = MAPPER.getSerializationConfig().introspect(javaType);
        final List<BeanPropertyDefinition> properties = description.findProperties();
        if (properties.isEmpty()) {
            return UNKNOWN;
        }

        exportedClasses.put(name, clazz);
        final String declaration = renderDeclaration(clazz);
        final TypeArguments typeArguments = TypeArguments.ofClass(clazz);
        types.put(declaration, "");
        final String body = sortByDeclaration(clazz, properties).stream()
                .map(property -> renderProperty(property, typeArguments))
                .collect(Collectors.joining("\n", "{\n", "\n}"));
        types.put(declaration, body);

        return name;
    }

    private boolean isExported(final Class<?> clazz) {
        final Class<?> exportedClass = exportedClasses.get(clazz.getSimpleName());
        if (exportedClass != null && exportedClass != clazz) {
            throw new IllegalStateException(exportedClass.getName() + " and " + clazz.getName()
                    + " would both be exported as " + clazz.getSimpleName() + ". Rename one of them.");
        }

        return exportedClass != null;
    }

    private static String renderDeclaration(final Class<?> clazz) {
        final TypeVariable<?>[] variables = clazz.getTypeParameters();
        return variables.length == 0
                ? clazz.getSimpleName()
                : clazz.getSimpleName()
                        + Arrays.stream(variables)
                                .map(TypeVariable::getName)
                                .collect(Collectors.joining(", ", "<", ">"));
    }

    private static List<BeanPropertyDefinition> sortByDeclaration(
            final Class<?> clazz, final List<BeanPropertyDefinition> properties) {
        final Map<String, Integer> fieldOrder = buildDeclaredFieldOrder(clazz);
        final List<BeanPropertyDefinition> ordered = new ArrayList<>(properties);
        ordered.sort(Comparator.comparingInt((final BeanPropertyDefinition property) ->
                        fieldOrder.getOrDefault(property.getInternalName(), Integer.MAX_VALUE))
                .thenComparing(BeanPropertyDefinition::getName));

        return ordered;
    }

    private static Map<String, Integer> buildDeclaredFieldOrder(final Class<?> clazz) {
        final Map<String, Integer> order = new LinkedHashMap<>();
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            for (final Field field : current.getDeclaredFields()) {
                order.putIfAbsent(field.getName(), order.size());
            }
        }

        return order;
    }

    private String renderProperty(final BeanPropertyDefinition property, final TypeArguments typeArguments) {
        final String tsType = toTypeScript(readPropertyType(property), typeArguments);
        final String rendered = NullableUtil.isNullable(property) ? tsType + " | null" : tsType;
        return "  " + PropertyNameUtil.renderPropertyName(property.getName()) + ": " + rendered + ";";
    }

    private static Type readPropertyType(final BeanPropertyDefinition property) {
        return switch (property.getAccessor().getMember()) {
            case Method method -> method.getGenericReturnType();
            case Field field -> field.getGenericType();
            case null, default -> Object.class;
        };
    }
}
