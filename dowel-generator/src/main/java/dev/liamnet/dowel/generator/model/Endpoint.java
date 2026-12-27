package dev.liamnet.dowel.generator.model;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Optional;

public record Endpoint(
        String requestName,
        String httpMethod,
        String path,
        List<Param> pathParams,
        List<Param> queryParams,
        List<Param> requestParts,
        Optional<Type> body,
        Type response,
        boolean isStream) {}
