package dev.liamnet.dowel.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.liamnet.dowel.generator.constantfixture.SharedValues;
import dev.liamnet.dowel.generator.model.Constant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConstantScannerTest {

    private final List<Constant> constants = new ConstantScanner(SharedValues.class.getPackageName()).scan();

    @Test
    void discoversOnlyAnnotatedFields() {
        assertEquals(4, constants.size(), "scans exactly the four annotated fields");
        assertTrue(
                constants.stream().noneMatch(constant -> "NOT_EXPORTED".equals(constant.name())),
                "ignores unannotated static finals");
    }

    @Test
    void appliesNameOverrideAndSortsByName() {
        assertEquals(
                List.of("FEATURE_FLAG", "MAX_PAGE_SIZE", "PATH_SEPARATOR", "WIDGET_KIND"),
                constants.stream().map(Constant::name).toList(),
                "uses the annotation override and sorts constants by name");
    }

    @Test
    void readsCompileTimeValuesFromBytecode() {
        assertEquals("gizmo", named("WIDGET_KIND").literal(), "reads the string literal");
        assertEquals(50, named("MAX_PAGE_SIZE").literal(), "reads the int literal");
        assertEquals(true, named("FEATURE_FLAG").literal(), "normalizes the boolean literal from its bytecode form");
        assertEquals('/', named("PATH_SEPARATOR").literal(), "normalizes the char literal from its bytecode form");
    }

    private Constant named(final String name) {
        return constants.stream()
                .filter(constant -> constant.name().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
