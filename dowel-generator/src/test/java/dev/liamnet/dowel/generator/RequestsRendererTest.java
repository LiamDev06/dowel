package dev.liamnet.dowel.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.liamnet.dowel.generator.constantfixture.SharedValues;
import dev.liamnet.dowel.generator.enumerrorfixture.WidgetInactiveException;
import dev.liamnet.dowel.generator.fixture.WidgetController;
import dev.liamnet.dowel.generator.genericfixture.GenericController;
import dev.liamnet.dowel.generator.model.Constant;
import dev.liamnet.dowel.generator.model.Endpoint;
import dev.liamnet.dowel.generator.model.ErrorType;
import dev.liamnet.dowel.generator.paramfixture.ParamController;
import dev.liamnet.dowel.generator.pojofixture.PojoController;
import dev.liamnet.dowel.generator.scanfixture.VerbController;
import dev.liamnet.dowel.generator.streamfixture.CounterController;
import dev.liamnet.dowel.generator.textfixture.TextController;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.util.StringUtils;

class RequestsRendererTest {

    @Test
    void rendersExpectedTypeScriptForFixtures() {
        final List<Endpoint> endpoints = new ControllerScanner(WidgetController.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(golden("widgets.gen.ts"), actual, "rendered typescript should match widgets golden fixture");
    }

    @Test
    void rendersPathAndQueryParams() {
        final List<Endpoint> endpoints = new ControllerScanner(ParamController.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(
                golden("things.gen.ts"),
                actual,
                "rendered typescript should match path and query params golden fixture");
    }

    @Test
    void rendersPojoAndDataClassTypes() {
        final List<Endpoint> endpoints = new ControllerScanner(PojoController.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(
                golden("pojos.gen.ts"),
                actual,
                "rendered typescript should match pojo and data class types golden fixture");
    }

    @Test
    void rendersStreams() {
        final List<Endpoint> endpoints = new ControllerScanner(CounterController.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(golden("counters.gen.ts"), actual, "rendered typescript should match streams golden fixture");
    }

    @Test
    void rendersGenericTypes() {
        final List<Endpoint> endpoints = new ControllerScanner(GenericController.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(golden("generics.gen.ts"), actual, "a generic class keeps its type arguments");
    }

    @Test
    void rendersStringsAsText() {
        final List<Endpoint> endpoints = new ControllerScanner(TextController.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(golden("texts.gen.ts"), actual, "only a String is text, not everything typed string");
    }

    @Test
    void refusesTwoClassesWithTheSameName() {
        final List<Endpoint> endpoints =
                new ArrayList<>(new ControllerScanner(GenericController.class.getPackageName()).scan());
        endpoints.addAll(new ControllerScanner(VerbController.class.getPackageName()).scan());
        final RequestsRenderer renderer = new RequestsRenderer();

        assertThrows(
                IllegalStateException.class,
                () -> renderer.renderRequests(endpoints),
                "both packages have an Item, and one would replace the other");
    }

    @Test
    void refusesTwoRequestsWithTheSameName() {
        final List<Endpoint> endpoints =
                new ArrayList<>(new ControllerScanner(CounterController.class.getPackageName()).scan());
        endpoints.addAll(endpoints);
        final RequestsRenderer renderer = new RequestsRenderer();

        assertThrows(
                IllegalStateException.class,
                () -> renderer.renderRequests(endpoints),
                "overloaded methods and controllers that share a name would be exported twice");
    }

    @Test
    void rendersErrorFileWithUnion() {
        final List<ErrorType> errors = new ErrorScanner("dev.liamnet.dowel.generator.errorfixture").scan();

        final String actual = new RequestsRenderer().renderErrors(errors);

        assertEquals(
                golden("errors.gen.ts"), actual, "rendered error file should match golden fixture with union type");
    }

    @Test
    void refusesAnEnumInAnException() {
        final List<ErrorType> errors = new ErrorScanner(WidgetInactiveException.class.getPackageName()).scan();
        final RequestsRenderer renderer = new RequestsRenderer();

        assertThrows(
                IllegalStateException.class,
                () -> renderer.renderErrors(errors),
                "the enum would be exported by both generated files");
    }

    @Test
    void emitsSharedTypeOnlyOnce() {
        final List<Endpoint> endpoints = new ControllerScanner(VerbController.class.getPackageName()).scan();

        final String output = new RequestsRenderer().renderRequests(endpoints);

        assertEquals(6, endpoints.size(), "verb controller should scan into six endpoints");
        assertEquals(
                1,
                StringUtils.countOccurrencesOf(output, "export type Item = "),
                "shared Item type should be emitted only once");
        assertEquals(
                1,
                StringUtils.countOccurrencesOf(output, "export type Payload = "),
                "shared Payload type should be emitted only once");
    }

    @Test
    void rendersConstantsFile() {
        final List<Constant> constants = new ConstantScanner(SharedValues.class.getPackageName()).scan();

        final String actual = new RequestsRenderer().renderConstants(constants);

        assertEquals(golden("constants.gen.ts"), actual, "rendered constants file should match golden fixture");
    }

    private static String golden(final String name) {
        try (InputStream stream = RequestsRendererTest.class.getResourceAsStream("/expected/" + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing golden file " + name);
            }

            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
