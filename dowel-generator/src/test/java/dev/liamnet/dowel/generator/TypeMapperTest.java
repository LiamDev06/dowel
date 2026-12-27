package dev.liamnet.dowel.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.liamnet.dowel.generator.fixture.Containers;
import dev.liamnet.dowel.generator.fixture.TreeNode;
import dev.liamnet.dowel.generator.fixture.WidgetResponse;
import dev.liamnet.dowel.generator.pojofixture.AnnotatedPojo;
import dev.liamnet.dowel.generator.pojofixture.DataPojo;
import dev.liamnet.dowel.generator.pojofixture.GetterPojo;
import dev.liamnet.dowel.generator.pojofixture.PlainPojo;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TypeMapperTest {

    private static final String NUMBER = "number";
    private static final String WIDGET_RESPONSE = "WidgetResponse";

    private final TypeMapper mapper = new TypeMapper();

    @Test
    void mapsScalarTypes() {
        assertEquals(
                "string",
                mapper.toTypeScript(componentType(WidgetResponse.class, "name")),
                "WidgetResponse name maps to TS string");
        assertEquals(
                "string",
                mapper.toTypeScript(componentType(WidgetResponse.class, "id")),
                "WidgetResponse id maps to TS string");
        assertEquals(
                NUMBER,
                mapper.toTypeScript(componentType(WidgetResponse.class, "quantity")),
                "WidgetResponse quantity maps to TS number");
        assertEquals(
                "boolean",
                mapper.toTypeScript(componentType(WidgetResponse.class, "active")),
                "WidgetResponse active maps to TS boolean");
    }

    @Test
    void mapsNumberVariants() {
        assertEquals(NUMBER, mapper.toTypeScript(long.class), "long maps to TS number");
        assertEquals(NUMBER, mapper.toTypeScript(double.class), "double maps to TS number");
        assertEquals(NUMBER, mapper.toTypeScript(Long.class), "boxed Long maps to TS number");
        assertEquals(NUMBER, mapper.toTypeScript(BigDecimal.class), "BigDecimal maps to TS number");
    }

    @Test
    void mapsArrays() {
        assertEquals("string[]", mapper.toTypeScript(String[].class), "String array maps to TS string[]");
        assertEquals("number[]", mapper.toTypeScript(int[].class), "int array maps to TS number[]");
    }

    @Test
    void mapsContainerTypes() {
        assertEquals(
                "string[]",
                mapper.toTypeScript(componentType(WidgetResponse.class, "tags")),
                "WidgetResponse tags maps to TS string[]");
        assertEquals(
                "string | null",
                mapper.toTypeScript(componentType(WidgetResponse.class, "nickname")),
                "WidgetResponse nickname maps to nullable TS string");
        assertEquals(
                "Record<string, number>",
                mapper.toTypeScript(componentType(WidgetResponse.class, "scores")),
                "WidgetResponse scores maps to TS Record<string, number>");
    }

    @Test
    void mapsContainersOfRecords() {
        assertEquals(
                "Address[]",
                mapper.toTypeScript(componentType(Containers.class, "addresses")),
                "Containers addresses maps to TS Address[]");
        assertEquals(
                "Address | null",
                mapper.toTypeScript(componentType(Containers.class, "maybe")),
                "Containers maybe maps to nullable TS Address");
        assertEquals(
                "Record<string, Address>",
                mapper.toTypeScript(componentType(Containers.class, "byId")),
                "Containers byId maps to TS Record<string, Address>");
        assertEquals(
                "string[]",
                mapper.toTypeScript(componentType(Containers.class, "names")),
                "Containers names maps to TS string[]");
        assertTrue(mapper.getNamedTypes().containsKey("Address"), "Address registered as named type");
    }

    @Test
    void mapsTemporalTypesToString() {
        assertEquals(
                "string",
                mapper.toTypeScript(componentType(WidgetResponse.class, "createdAt")),
                "WidgetResponse createdAt maps to TS string");
    }

    @Test
    void mapsEnumToItsNameAndKeepsItsValues() {
        assertEquals(
                "Status",
                mapper.toTypeScript(componentType(WidgetResponse.class, "status")),
                "WidgetResponse status enum maps to its own TS type name");
        assertEquals(
                Map.of("Status", List.of("ACTIVE", "INACTIVE")),
                mapper.getEnumValues(),
                "Status registered with its values in their order");
    }

    @Test
    void mapsVoidType() {
        assertEquals("void", mapper.toTypeScript(void.class), "void maps to TS void");
    }

    @Test
    void mapsUnknownTypeToUnknown() {
        assertEquals("unknown", mapper.toTypeScript(Object.class), "unknown type maps to TS unknown");
    }

    @Test
    void registersRecordsAndRendersFields() {
        assertEquals(
                WIDGET_RESPONSE,
                mapper.toTypeScript(WidgetResponse.class),
                "WidgetResponse record maps to its own TS type name");

        assertTrue(mapper.getNamedTypes().containsKey(WIDGET_RESPONSE), "WidgetResponse registered as named type");
        assertTrue(mapper.getNamedTypes().containsKey("Address"), "Address registered as named type");

        final String body = mapper.getNamedTypes().get(WIDGET_RESPONSE);
        assertTrue(body.contains("name: string;"), "WidgetResponse body includes name field as string");
        assertTrue(body.contains("createdAt: string;"), "WidgetResponse body includes createdAt field as string");
        assertTrue(body.contains("address: Address;"), "WidgetResponse body includes address field as Address");
    }

    @Test
    void appliesNullableOnlyToAnnotatedFields() {
        mapper.toTypeScript(WidgetResponse.class);
        final String body = mapper.getNamedTypes().get(WIDGET_RESPONSE);
        assertTrue(body.contains("note: string | null;"), "WidgetResponse note field is nullable string");
        assertTrue(body.contains("name: string;"), "WidgetResponse name field remains non-nullable string");
    }

    @Test
    void handlesRecursiveRecordsWithoutLooping() {
        assertEquals("TreeNode", mapper.toTypeScript(TreeNode.class), "TreeNode record maps to its own TS type name");
        assertTrue(mapper.getNamedTypes().containsKey("TreeNode"), "TreeNode registered as named type");
        assertTrue(
                mapper.getNamedTypes().get("TreeNode").contains("children: TreeNode[];"),
                "TreeNode body includes recursive children field as TreeNode[]");
    }

    private static Type componentType(final Class<?> record, final String name) {
        for (final RecordComponent component : record.getRecordComponents()) {
            if (component.getName().equals(name)) {
                return component.getGenericType();
            }
        }

        throw new IllegalArgumentException("No component named " + name);
    }

    @Test
    void mapsLombokGetterPojo() {
        assertEquals(
                "{\n  test: string;\n}", bodyOf(GetterPojo.class), "maps lombok @Getter pojo field to ts property");
    }

    @Test
    void mapsLombokDataPojo() {
        assertEquals("{\n  test: string;\n}", bodyOf(DataPojo.class), "maps lombok @Data pojo field to ts property");
    }

    @Test
    void mapsPlainPojoWithHandWrittenGetter() {
        assertEquals(
                "{\n  test: string;\n}",
                bodyOf(PlainPojo.class),
                "maps plain pojo with hand-written getter to ts property");
    }

    @Test
    void honorsJsonPropertyAndNullableOnPojo() {
        final String body = bodyOf(AnnotatedPojo.class);
        assertEquals(
                "{\n  display_name: string;\n  note: string | null;\n}",
                body,
                "honors @JsonProperty renaming and nullable annotation on pojo fields");
    }

    private String bodyOf(final Class<?> clazz) {
        return mapper.getNamedTypes().get(mapper.toTypeScript(clazz));
    }
}
