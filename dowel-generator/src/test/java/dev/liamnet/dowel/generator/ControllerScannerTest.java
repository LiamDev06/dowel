package dev.liamnet.dowel.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.liamnet.dowel.generator.fixture.WidgetController;
import dev.liamnet.dowel.generator.model.Endpoint;
import dev.liamnet.dowel.generator.model.Param;
import dev.liamnet.dowel.generator.paramfixture.ParamController;
import dev.liamnet.dowel.generator.scanfixture.VerbController;
import dev.liamnet.dowel.generator.untypedstreamfixture.UntypedStreamController;
import java.util.List;
import org.junit.jupiter.api.Test;

class ControllerScannerTest {

    private static final String GET = "GET";

    private final List<Endpoint> widgets = new ControllerScanner(WidgetController.class.getPackageName()).scan();
    private final List<Endpoint> parameters = new ControllerScanner(ParamController.class.getPackageName()).scan();
    private final List<Endpoint> verbs = new ControllerScanner(VerbController.class.getPackageName()).scan();

    @Test
    void findsMappedEndpoints() {
        assertTrue(hasPath(widgets, "/api/widgets"), "scan discovers the mapped /api/widgets endpoint");
    }

    @Test
    void combinesHttpMethodPathAndBody() {
        final Endpoint post = endpointFor(widgets, "/api/widgets", "POST");
        assertEquals(
                "WidgetControllerCreateRequest",
                post.requestName(),
                "POST /api/widgets endpoint uses WidgetControllerCreateRequest as its request name");
        assertTrue(post.body().isPresent(), "POST /api/widgets endpoint has a request body");

        final Endpoint get = endpointFor(widgets, "/api/widgets", GET);
        assertTrue(get.body().isEmpty(), "GET /api/widgets endpoint has no request body");
    }

    @Test
    void skipsMethodAnnotatedWithCodegenIgnore() {
        assertFalse(
                hasPath(widgets, "/api/widgets/secret"), "method annotated with @CodegenIgnore is excluded from scan");
    }

    @Test
    void skipsControllerAnnotatedWithCodegenIgnore() {
        assertFalse(hasPath(widgets, "/api/hidden"), "controller annotated with @CodegenIgnore is excluded from scan");
    }

    private static boolean hasPath(final List<Endpoint> endpoints, final String path) {
        return endpoints.stream().anyMatch(endpoint -> endpoint.path().equals(path));
    }

    private static Endpoint endpointFor(final List<Endpoint> endpoints, final String path, final String httpMethod) {
        return endpoints.stream()
                .filter(endpoint ->
                        endpoint.path().equals(path) && endpoint.httpMethod().equals(httpMethod))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void extractsPathVariableFromParameterName() {
        final Endpoint get = endpointFor(parameters, "/api/things/{id}", GET);
        assertEquals(1, get.pathParams().size(), "extracts single path variable from parameter name");
        assertEquals("id", get.pathParams().getFirst().name(), "path variable name matches parameter name id");
        assertTrue(get.pathParams().getFirst().required(), "path variable id is required");
        assertTrue(get.queryParams().isEmpty(), "get endpoint has no query params");
        assertTrue(get.body().isEmpty(), "get endpoint has no body");
    }

    @Test
    void usesExplicitPathVariableAnnotationName() {
        final Endpoint byCode = endpointFor(parameters, "/api/things/by-code/{code}", GET);
        assertEquals(
                "code",
                byCode.pathParams().getFirst().name(),
                "path variable name uses explicit PathVariable annotation value code");
    }

    @Test
    void extractsQueryParamsWithRequiredFlag() {
        final Endpoint search = endpointFor(parameters, "/api/things", GET);
        assertEquals(2, search.queryParams().size(), "extracts both query params from things endpoint");
        assertTrue(param(search.queryParams(), "query").required(), "query param query is required");
        assertFalse(param(search.queryParams(), "limit").required(), "limit query param is not required");
        assertTrue(search.pathParams().isEmpty(), "things endpoint has no path params");
    }

    @Test
    void extractsCombinedPathQueryAndBody() {
        final Endpoint addTag = endpointFor(parameters, "/api/things/{id}/tags", "POST");
        assertEquals(1, addTag.pathParams().size(), "combined endpoint extracts single path param");
        assertEquals(1, addTag.queryParams().size(), "combined endpoint extracts single query param");
        assertTrue(addTag.body().isPresent(), "combined endpoint body is present");
    }

    @Test
    void extractsMultipartRequestParts() {
        final Endpoint upload = endpointFor(parameters, "/api/things/upload", "POST");

        assertEquals(2, upload.requestParts().size(), "extracts both multipart fields");
        assertEquals("name", upload.requestParts().getFirst().name(), "uses the parameter name by default");
        assertEquals("archive", upload.requestParts().getLast().name(), "uses the explicit request part name");
        assertTrue(upload.body().isEmpty(), "multipart endpoint has no JSON body");
    }

    private static Param param(final List<Param> params, final String name) {
        return params.stream()
                .filter(candidate -> candidate.name().equals(name))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void discoversAllHttpVerbs() {
        assertTrue(hasMethod("PUT"), "discovers PUT endpoint");
        assertTrue(hasMethod("DELETE"), "discovers DELETE endpoint");
        assertTrue(hasMethod("PATCH"), "discovers PATCH endpoint");
    }

    @Test
    void unwrapsResponseEntity() {
        final Endpoint patch = endpointForMethod("PATCH");
        assertEquals("Item", new TypeMapper().toTypeScript(patch.response()), "unwraps ResponseEntity to inner type");
    }

    @Test
    void rejectsStreamWithoutServerSentEvents() {
        final ControllerScanner scanner = new ControllerScanner(UntypedStreamController.class.getPackageName());

        assertThrows(IllegalStateException.class, scanner::scan, "a stream's events are typed ServerSentEvents");
    }

    @Test
    void mapsVoidReturnToVoid() {
        final Endpoint delete = endpointForMethod("DELETE");
        assertEquals("void", new TypeMapper().toTypeScript(delete.response()), "maps void return type to void");
    }

    @Test
    void combinesTrailingSlashBaseWithEmptyMethodPath() {
        assertTrue(hasPath(verbs, "/api/edge"), "combines trailing slash base with empty method path");
    }

    @Test
    void normalizesSlashesBetweenBaseAndMethod() {
        assertTrue(hasPath(verbs, "/api/edge/sub"), "normalizes slashes between base and method path");
    }

    @Test
    void supportsControllerWithoutBasePath() {
        assertTrue(hasPath(verbs, "/api/direct"), "supports controller without base path");
    }

    private boolean hasMethod(final String httpMethod) {
        return verbs.stream().anyMatch(endpoint -> endpoint.httpMethod().equals(httpMethod));
    }

    private Endpoint endpointForMethod(final String httpMethod) {
        return verbs.stream()
                .filter(endpoint -> endpoint.httpMethod().equals(httpMethod))
                .findFirst()
                .orElseThrow();
    }
}
