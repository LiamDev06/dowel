package dev.liamnet.dowel.generator;

import dev.liamnet.dowel.generator.model.Constant;
import dev.liamnet.dowel.server.CodegenConstant;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.asm.AnnotationVisitor;
import org.springframework.asm.ClassReader;
import org.springframework.asm.ClassVisitor;
import org.springframework.asm.FieldVisitor;
import org.springframework.asm.Opcodes;
import org.springframework.core.io.Resource;

public final class ConstantScanner {

    private static final String ANNOTATION_DESCRIPTOR = CodegenConstant.class.descriptorString();

    private final String basePackage;

    public ConstantScanner(final String basePackage) {
        this.basePackage = basePackage;
    }

    public List<Constant> scan() {
        final List<Constant> constants = new ArrayList<>();
        for (final Resource resource : ClasspathScanUtil.listClassFiles(basePackage)) {
            collect(resource, constants);
        }

        constants.sort(Comparator.comparing(Constant::name));
        return constants;
    }

    private static void collect(final Resource resource, final List<Constant> constants) {
        try (InputStream stream = resource.getInputStream()) {
            new ClassReader(stream)
                    .accept(
                            new ConstantClassVisitor(constants),
                            ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
        } catch (final IOException exception) {
            throw new UncheckedIOException("Failed to read " + resource, exception);
        }
    }

    private static final class ConstantClassVisitor extends ClassVisitor {

        private final List<Constant> sink;

        ConstantClassVisitor(final List<Constant> sink) {
            super(Opcodes.ASM9);
            this.sink = sink;
        }

        @Override
        public FieldVisitor visitField(
                final int access,
                final String name,
                final String descriptor,
                final String signature,
                final Object literal) {
            return new ConstantFieldVisitor(name, descriptor, literal, sink);
        }
    }

    private static final class ConstantFieldVisitor extends FieldVisitor {

        private final String fieldName;
        private final String descriptor;
        private final Object literal;
        private final List<Constant> sink;
        private String exportName;
        private boolean shared;

        ConstantFieldVisitor(
                final String fieldName, final String descriptor, final Object literal, final List<Constant> sink) {
            super(Opcodes.ASM9);
            this.fieldName = fieldName;
            this.descriptor = descriptor;
            this.literal = literal;
            this.sink = sink;
            this.exportName = fieldName;
        }

        @Override
        public AnnotationVisitor visitAnnotation(final String annotationDescriptor, final boolean visible) {
            if (!ANNOTATION_DESCRIPTOR.equals(annotationDescriptor)) {
                return null;
            }

            shared = true;
            return new AnnotationVisitor(Opcodes.ASM9) {
                @Override
                public void visit(final String name, final Object attribute) {
                    if ("value".equals(name) && attribute instanceof String override && !override.isEmpty()) {
                        exportName = override;
                    }
                }
            };
        }

        @Override
        public void visitEnd() {
            if (!shared) {
                return;
            }

            if (literal == null) {
                throw new IllegalStateException(
                        "@CodegenConstant field '" + fieldName + "' must be a static final compile-time constant");
            }

            sink.add(new Constant(exportName, normalize(descriptor, literal)));
        }

        /** The bytecode reader delivers {@code boolean} and {@code char} constants as {@link Integer}. */
        private static Object normalize(final String descriptor, final Object literal) {
            return switch (descriptor) {
                case "Z" -> ((Integer) literal) != 0;
                case "C" -> (char) (int) (Integer) literal;
                default -> literal;
            };
        }
    }
}
