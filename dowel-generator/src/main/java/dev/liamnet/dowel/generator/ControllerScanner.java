package dev.liamnet.dowel.generator;

import dev.liamnet.dowel.generator.model.Endpoint;
import dev.liamnet.dowel.generator.model.Param;
import dev.liamnet.dowel.server.DowelIgnore;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.core.annotation.MergedAnnotation;
import org.springframework.core.annotation.MergedAnnotations;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ValueConstants;
import reactor.core.publisher.Flux;

public final class ControllerScanner {

    /** A path variable with a regex, which may hold braces of its own: {@code {code:[a-z]{3}}}. */
    private static final Pattern CONSTRAINED_PATH_VARIABLE = Pattern.compile("\\{([^{}:]+):(?:[^{}]|\\{[^{}]*\\})*\\}");

    private final String basePackage;

    public ControllerScanner(final String basePackage) {
        this.basePackage = basePackage;
    }

    public List<Endpoint> scan() {
        final List<Endpoint> endpoints = new ArrayList<>();
        for (final Class<?> controller :
                ClasspathScanUtil.listCandidateClasses(basePackage, new AnnotationTypeFilter(RestController.class))) {
            if (isIgnored(controller)) {
                continue;
            }

            final String basePath = readPath(MergedAnnotations.from(controller).get(RequestMapping.class));

            for (final Method method : controller.getDeclaredMethods()) {
                final MergedAnnotation<RequestMapping> mapping =
                        MergedAnnotations.from(method).get(RequestMapping.class);
                if (mapping.isPresent() && !isIgnored(method)) {
                    endpoints.add(toEndpoint(controller.getSimpleName(), method, mapping, basePath));
                }
            }
        }

        endpoints.sort(Comparator.comparing(Endpoint::path).thenComparing(Endpoint::httpMethod));
        return endpoints;
    }

    private static boolean isIgnored(final AnnotatedElement element) {
        return element.isAnnotationPresent(DowelIgnore.class);
    }

    private Endpoint toEndpoint(
            final String controllerName,
            final Method method,
            final MergedAnnotation<RequestMapping> mapping,
            final String basePath) {
        final String requestName = controllerName + StringUtils.capitalize(method.getName()) + "Request";
        final String httpMethod = readHttpMethod(mapping);
        final String path = CONSTRAINED_PATH_VARIABLE
                .matcher(combinePaths(basePath, readPath(mapping)))
                .replaceAll("{$1}");
        final List<Param> pathParams = new ArrayList<>();
        final List<Param> queryParams = new ArrayList<>();
        final List<Param> requestParts = new ArrayList<>();
        Optional<Type> body = Optional.empty();

        for (final Parameter parameter : method.getParameters()) {
            final MergedAnnotations annotations = MergedAnnotations.from(parameter);
            if (annotations.isPresent(RequestBody.class)) {
                body = Optional.of(parameter.getParameterizedType());
            } else if (annotations.isPresent(PathVariable.class)) {
                pathParams.add(toPathParam(parameter, annotations.get(PathVariable.class)));
            } else if (annotations.isPresent(RequestParam.class)) {
                queryParams.add(toQueryParam(parameter, annotations.get(RequestParam.class)));
            } else if (annotations.isPresent(RequestPart.class)) {
                requestParts.add(toRequestPart(parameter, annotations.get(RequestPart.class)));
            }
        }

        if (body.isPresent() && !requestParts.isEmpty()) {
            throw new IllegalStateException("An endpoint cannot combine @RequestBody and @RequestPart");
        }

        final Type returnType = method.getGenericReturnType();
        final boolean isStream = method.getReturnType() == Flux.class;
        final Type response = isStream ? unwrapStream(returnType) : unwrapResponseEntity(returnType);
        return new Endpoint(
                requestName, httpMethod, path, pathParams, queryParams, requestParts, body, response, isStream);
    }

    private static Param toPathParam(final Parameter parameter, final MergedAnnotation<?> annotation) {
        return new Param(readParamName(annotation, parameter), parameter.getParameterizedType(), true);
    }

    private static Param toQueryParam(final Parameter parameter, final MergedAnnotation<?> annotation) {
        Type type = parameter.getParameterizedType();
        boolean required = annotation.getBoolean("required")
                && ValueConstants.DEFAULT_NONE.equals(annotation.getString("defaultValue"));
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == Optional.class) {
            type = parameterized.getActualTypeArguments()[0];
            required = false;
        }

        return new Param(readParamName(annotation, parameter), type, required);
    }

    private static Param toRequestPart(final Parameter parameter, final MergedAnnotation<?> annotation) {
        return new Param(
                readParamName(annotation, parameter),
                parameter.getParameterizedType(),
                annotation.getBoolean("required"));
    }

    private static String readParamName(final MergedAnnotation<?> annotation, final Parameter parameter) {
        final String declared = annotation.getString("name");
        return declared.isEmpty() ? parameter.getName() : declared;
    }

    private static Type unwrapResponseEntity(final Type type) {
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == ResponseEntity.class) {
            return parameterized.getActualTypeArguments()[0];
        }

        return type;
    }

    private static Type unwrapStream(final Type type) {
        if (type instanceof ParameterizedType stream
                && stream.getActualTypeArguments()[0] instanceof ParameterizedType event
                && event.getRawType() == ServerSentEvent.class) {
            return event.getActualTypeArguments()[0];
        }

        throw new IllegalStateException("A streaming endpoint returns Flux<ServerSentEvent<T>>, not " + type);
    }

    private static String readPath(final MergedAnnotation<RequestMapping> mapping) {
        if (!mapping.isPresent()) {
            return "";
        }

        final String[] paths = mapping.getStringArray("path");
        return paths.length == 0 ? "" : paths[0];
    }

    private static String readHttpMethod(final MergedAnnotation<RequestMapping> mapping) {
        final RequestMethod[] methods = mapping.getEnumArray("method", RequestMethod.class);
        return methods.length == 0 ? "GET" : methods[0].name();
    }

    private static String combinePaths(final String base, final String path) {
        final String joined = (base + "/" + path).replaceAll("/+", "/");
        if (joined.length() > 1 && joined.endsWith("/")) {
            return joined.substring(0, joined.length() - 1);
        }

        return joined.isEmpty() ? "/" : joined;
    }
}
