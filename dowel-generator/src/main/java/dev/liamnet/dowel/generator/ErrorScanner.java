package dev.liamnet.dowel.generator;

import dev.liamnet.dowel.generator.model.ErrorType;
import dev.liamnet.dowel.generator.model.Param;
import dev.liamnet.dowel.server.CodegenException;
import dev.liamnet.dowel.server.CodegenExceptionUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.core.type.filter.AssignableTypeFilter;

public final class ErrorScanner {

    private final String basePackage;

    public ErrorScanner(final String basePackage) {
        this.basePackage = basePackage;
    }

    public List<ErrorType> scan() {
        final List<ErrorType> errors = new ArrayList<>();
        for (final Class<?> type :
                ClasspathScanUtil.listCandidateClasses(basePackage, new AssignableTypeFilter(CodegenException.class))) {
            if (Modifier.isAbstract(type.getModifiers())) {
                continue;
            }

            errors.add(toErrorType(type));
        }

        errors.sort(Comparator.comparing(ErrorType::typeName));
        return errors;
    }

    private static ErrorType toErrorType(final Class<?> type) {
        final List<Param> params = new ArrayList<>();
        for (final Field field : CodegenExceptionUtil.listParamFields(type)) {
            params.add(new Param(field.getName(), field.getGenericType(), true));
        }

        final String className = type.getSimpleName();
        return new ErrorType(
                className.replaceFirst("Exception$", "Error"), CodegenExceptionUtil.formatCode(type), params);
    }
}
