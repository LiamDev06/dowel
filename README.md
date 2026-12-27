# Dowel

Generates a typed TypeScript client from a Spring server, straight from its compiled controllers.

- No OpenAPI in between, and the server doesn't have to run.
- Every endpoint becomes a request class with typed path, query and body, and a typed response.
- Exceptions become a typed union, so the client can handle each error with its own params.
- Server-sent event streams, enums and shared constants are typed too.

You write this in Java:

```java
@GetMapping("/{id}")
public Note get(@PathVariable final long id) { ... }
```

and call it like this in TypeScript, where `result.data` is a `Note`:

```ts
const result = await api.send(new NoteControllerGetRequest({ id: 1 }));
```

| Module | What it is | Depends on |
|---|---|---|
| `dowel-generator` | Reads the server's classes and writes the client, at build time | Spring, Jackson, Reactor |
| `dowel-server` | What the server marks its code with | Nothing |
| `dowel-client` | The npm package the generated client runs on | `eventsource-parser` |

## Install

Requires Java 21 or newer. Tested with Spring Boot 3.5 and 4.2.

Dowel isn't published yet. Until it is, [build it yourself](#using-a-local-build) first.

In the server's `build.gradle.kts`:

```kotlin
val dowel: Configuration by configurations.creating {
    extendsFrom(configurations.runtimeClasspath.get())
}

dependencies {
    implementation("dev.liamnet:dowel-server:0.1.0")
    dowel("dev.liamnet:dowel-generator:0.1.0")
}

tasks.register<JavaExec>("generateApiClient") {
    classpath(sourceSets["main"].output, dowel)
    mainClass.set("dev.liamnet.dowel.generator.CodegenMain")
    // The package to scan, and the directory to write the client to
    args("com.example.app", file("../web/src/api").absolutePath)
}
```

The generator stays out of your server: only `dowel-server`, which has no dependencies, ships with it.

In the web app:

```
pnpm add dowel-client
```

## Getting started

**1. Write a controller.** There is nothing to add to it:

```java
public enum NoteColor { YELLOW, BLUE }

public record Note(long id, String text, NoteColor color, Instant createdAt) {}

public record NewNote(String text, NoteColor color) {}

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    @GetMapping
    public List<Note> list(@RequestParam final Optional<NoteColor> color) { ... }

    @GetMapping("/{id}")
    public Note get(@PathVariable final long id) { ... }

    @PostMapping
    public Note create(@RequestBody final NewNote newNote) { ... }
}
```

**2. Generate the client.** The output directory has to exist:

```
mkdir -p ../web/src/api
./gradlew generateApiClient
```

This writes `requests.gen.ts`, `errors.gen.ts` and `constants.gen.ts`. Each request is named after its controller and method:

```ts
export const NoteColor = ["YELLOW", "BLUE"] as const;
export type NoteColor = (typeof NoteColor)[number];

export type Note = {
  id: number;
  text: string;
  color: NoteColor;
  createdAt: string;
};

export class NoteControllerGetRequest extends ApiRequest<Note> {
  readonly method = "GET";
  readonly path = "/api/notes/{id}";

  constructor(override readonly pathParams: { id: number }) {
    super();
  }
}
```

**3. Create the API client once**, for example in `src/api.ts`:

```ts
import { createApiClient } from "dowel-client";
import type { ApiError } from "./api/errors.gen";

export const api = createApiClient<ApiError>({
  baseUrl: "http://localhost:8080",
  streamHeartbeatSeconds: 15, // only matters for streams, see below
});
```

**4. Send requests:**

```ts
import { NoteControllerCreateRequest, NoteControllerListRequest } from "./api/requests.gen";
import { api } from "./api";

const created = await api.send(new NoteControllerCreateRequest({ text: "Buy milk", color: "YELLOW" }));
if (created.ok) {
  console.log(created.data.id);
} else {
  console.log(created.error.message);
}

await api.send(new NoteControllerListRequest());
await api.send(new NoteControllerListRequest({ color: "BLUE" }));
```

Generate again whenever the API changes, and the type checker points at every call that no longer fits.

## Requests

The constructor takes what the endpoint needs, in this order: path params, query, body. What it doesn't need is left out.

| In the controller | In the request |
|---|---|
| `@PathVariable` | `pathParams` |
| `@RequestParam` | `query`, optional when it is an `Optional` or has `required = false` |
| `@RequestBody` | `body`, sent as JSON, or as plain text when it is a `String` |
| `@RequestPart` | `body`, sent as multipart form data |
| Anything else, such as a `Principal` or `@RequestHeader` | Left out |

`send` doesn't throw when a request fails: it returns `{ ok: true, data }` or `{ ok: false, error }`.

Cookies are always sent. When the web app is on another origin than the server, its CORS setup has to allow that origin by name, with credentials.

Put `@CodegenIgnore` on a controller or a method to leave it out of the client.

### Uploading a file

```java
@PostMapping("/{id}/attachment")
public void attach(@PathVariable final long id, @RequestPart final MultipartFile file) { ... }
```

```ts
await api.send(new NoteControllerAttachRequest({ id: 1 }, { file }));
```

Use `@RequestPart` for the file, not `@RequestParam`. Other parts can be strings, numbers or booleans, but not objects.

### Throwing instead

Libraries such as TanStack Query expect a failed request to throw. A small wrapper keeps the types:

```ts
import type { ApiRequest, RequestResponse } from "dowel-client";

export class ApiFailure extends Error {
  constructor(readonly error: ApiError) {
    super(error.message);
  }
}

export async function sendOrThrow<TRequest extends ApiRequest<unknown>>(
  request: TRequest,
): Promise<RequestResponse<TRequest>> {
  const result = await api.send(request);
  if (!result.ok) {
    throw new ApiFailure(result.error);
  }

  return result.data;
}
```

## Types

| Java | TypeScript |
|---|---|
| Numbers | `number` |
| `String`, `char`, `UUID`, everything in `java.time` | `string` |
| `boolean` | `boolean` |
| Collections and arrays | `T[]` |
| `Map<K, V>` | `Record<K, V>` |
| `Optional<T>`, or a field with an annotation named `@Nullable` | `T \| null` |
| Enums | A union of the names, and an array of them to loop over |
| Records and classes | A type with the properties Jackson would write |
| Generic records and classes, such as `Page<Note>` | A generic type, `Page<Note>` |
| `MultipartFile` | `Blob` |
| `ResponseEntity<T>` | `T` |
| `void` | `void` |

A field is required unless it can be `null`. Dates arrive as strings, so turn them into a `Date` yourself.

## Errors

An exception that implements `CodegenException` gets a type. Its code comes from the class name, and its fields are the params:

```java
public final class NoteNotFoundException extends RuntimeException implements CodegenException {

    private final long noteId;

    public NoteNotFoundException(final long noteId) {
        super("No such note");
        this.noteId = noteId;
    }
}
```

**Every field the exception declares is sent to the client**, so keep anything private out of it.

The server has to answer with `code`, `message` and `params`:

```java
@RestControllerAdvice
public class ErrorHandler {

    public record ErrorResponse(String code, String message, Map<String, Object> params) {}

    @ExceptionHandler
    public ResponseEntity<ErrorResponse> handleNoteNotFound(final NoteNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(exception.code(), exception.getMessage(), exception.params()));
    }
}
```

All errors end up in one union, `ApiError`, so checking the code gives you the right params:

```ts
function describeError(error: ApiError): string {
  switch (error.code) {
    case "NOTE_NOT_FOUND":
      return `Note ${error.params.noteId} is gone`;
    case "NOTE_TOO_LONG":
      return `Keep it under ${error.params.maxLength} characters`;
    case "CLIENT_ERROR":
      return "Could not reach the server";
  }
}
```

`CLIENT_ERROR` is Dowel's own: there was no answer, or not one it could read. The union holds every error in the API, not only those an endpoint can throw.

## Streams

An endpoint that returns `Flux<ServerSentEvent<T>>` becomes a stream request:

```java
@GetMapping("/{id}/stream")
public Flux<ServerSentEvent<Note>> stream(@PathVariable final long id) { ... }
```

```ts
const abortController = new AbortController();

const error = await api.openStream(new NoteControllerStreamRequest({ id: 1 }), {
  signal: abortController.signal,
  onState: (note) => console.log(note.text),
});
```

It resolves with the reason when the connection ends.

The client gives up on a stream that is silent for twice `streamHeartbeatSeconds`, so the server should send something at least that often. An SSE comment is enough:

```java
final Flux<ServerSentEvent<Note>> heartbeats = Flux.interval(Duration.ofSeconds(15))
        .map(tick -> ServerSentEvent.<Note>builder().comment("heartbeat").build());

return Flux.merge(notes, heartbeats);
```

Reconnecting is up to you. This tries again after a lost connection, and stops when the server refuses:

```ts
async function watchNote(id: number, signal: AbortSignal, onNote: (note: Note) => void) {
  while (!signal.aborted) {
    const error = await api.openStream(new NoteControllerStreamRequest({ id }), { signal, onState: onNote });
    if (error.code !== "CLIENT_ERROR") {
      return error;
    }

    await new Promise((resolve) => setTimeout(resolve, 1000));
  }
}
```

## Constants

Share a limit with the web app instead of writing it twice:

```java
@CodegenConstant
public static final int MAX_NOTE_LENGTH = 500;
```

becomes

```ts
export const MAX_NOTE_LENGTH = 500;
```

It has to be a `static final` number, boolean or string the compiler knows the value of. Pass a name, `@CodegenConstant("NOTE_LIMIT")`, to export it as something else.

## Good to know

- Types are exported by their simple name, so generating fails when two classes in the API share one. The same goes for overloaded controller methods.
- Path and query parameters are named after the Java parameters, so compile with `-parameters`. Spring Boot's Gradle plugin already does.
- Only `@RestController` classes are read, with the first path and method of each mapping.

Not supported yet:

- Lists as query parameters. The generated client doesn't compile.
- Catch-all paths such as `/files/{*path}`.
- `Mono`, `CompletableFuture` and other asynchronous return types, except for `Flux<ServerSentEvent<T>>`.
- `byte[]` fields. They are typed as `number[]`, but Jackson sends a base64 string.
- A `@RequestParam` with only a `defaultValue` is still required in the client. Add `required = false` to make it optional.

## Development

```
./gradlew build                                # compile, test, checkstyle, pmd, spotless
cd dowel-client && pnpm install && pnpm check  # type check and test the client
```

`pnpm check` also type checks the generator's expected output against the client. Building requires JDK 25 and Node 24; the published Java artifacts target Java 21.

### Using a local build

```
./gradlew publishToMavenLocal
cd dowel-client && pnpm install && pnpm pack
```

Then add `mavenLocal()` to the server's repositories and use the version in `gradle.properties`, such as `0.1.0-SNAPSHOT`. In the web app, install the packed file:

```
pnpm add ../dowel/dowel-client/dowel-client-0.0.0.tgz
```

The client's real version is only filled in when it is released.

## License

Apache License 2.0. See [LICENSE](LICENSE).
