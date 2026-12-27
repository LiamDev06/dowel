package dev.liamnet.dowel.server;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a {@code static final} compile-time constant that is the single source of truth for a value
 * also needed by the TypeScript client. Codegen emits annotated fields to {@code constants.gen.ts} so
 * the frontend never duplicates the literal.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CodegenConstant {

    /** Overrides the name of the generated constant. Defaults to the field name when blank. */
    String value() default "";
}
