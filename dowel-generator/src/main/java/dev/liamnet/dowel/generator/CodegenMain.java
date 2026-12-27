package dev.liamnet.dowel.generator;

import dev.liamnet.dowel.generator.model.Constant;
import dev.liamnet.dowel.generator.model.Endpoint;
import dev.liamnet.dowel.generator.model.ErrorType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CodegenMain {

    private static final int ARGUMENT_COUNT = 2;

    private CodegenMain() {}

    public static void main(final String[] args) {
        if (args.length != ARGUMENT_COUNT) {
            throw new IllegalArgumentException(
                    "Expected the Java package to scan and the directory to write the TypeScript client to.");
        }

        final String basePackage = args[0];
        final Path directory = Path.of(args[1]);
        final RequestsRenderer renderer = new RequestsRenderer();

        final List<Endpoint> endpoints = new ControllerScanner(basePackage).scan();
        final List<ErrorType> errors = new ErrorScanner(basePackage).scan();
        final List<Constant> constants = new ConstantScanner(basePackage).scan();

        final Path requestsFile = write(directory.resolve("requests.gen.ts"), renderer.renderRequests(endpoints));
        System.out.println("Generated " + endpoints.size() + " request(s) to " + requestsFile.toAbsolutePath());

        final Path errorsFile = write(directory.resolve("errors.gen.ts"), renderer.renderErrors(errors));
        System.out.println("Generated " + errors.size() + " error(s) to " + errorsFile.toAbsolutePath());

        final Path constantsFile = write(directory.resolve("constants.gen.ts"), renderer.renderConstants(constants));
        System.out.println("Generated " + constants.size() + " constant(s) to " + constantsFile.toAbsolutePath());
    }

    private static Path write(final Path file, final String content) {
        try {
            Files.writeString(file, content, StandardCharsets.UTF_8);
        } catch (final IOException exception) {
            throw new UncheckedIOException("Failed to write " + file, exception);
        }

        return file;
    }
}
