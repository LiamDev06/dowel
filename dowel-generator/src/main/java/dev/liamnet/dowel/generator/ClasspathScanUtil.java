package dev.liamnet.dowel.generator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.core.type.filter.TypeFilter;

public final class ClasspathScanUtil {

    private ClasspathScanUtil() {}

    public static List<Class<?>> listCandidateClasses(final String basePackage, final TypeFilter filter) {
        final ClassPathScanningCandidateComponentProvider provider =
                new ClassPathScanningCandidateComponentProvider(false);
        provider.addIncludeFilter(filter);

        final List<Class<?>> classes = new ArrayList<>();
        for (final BeanDefinition candidate : provider.findCandidateComponents(basePackage)) {
            classes.add(loadClass(candidate.getBeanClassName()));
        }

        return classes;
    }

    public static List<Resource> listClassFiles(final String basePackage) {
        final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        final String pattern = "classpath*:" + basePackage.replace('.', '/') + "/**/*.class";
        try {
            return List.of(resolver.getResources(pattern));
        } catch (final IOException exception) {
            throw new UncheckedIOException("Failed to enumerate class files in " + basePackage, exception);
        }
    }

    private static Class<?> loadClass(final String className) {
        try {
            return Class.forName(className);
        } catch (final ClassNotFoundException exception) {
            throw new IllegalStateException("Could not load " + className, exception);
        }
    }
}
