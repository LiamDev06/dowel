import { describe, expect, it, vi } from "vitest";

import { ApiRequest, ApiStreamRequest, createApiClient } from "./client";

const STREAM_HEARTBEAT_SECONDS = 15;

class GetWidgetRequest extends ApiRequest<{ id: string }> {
  readonly method = "GET";
  readonly path = "/widgets/{widgetId}";

  constructor(
    override readonly pathParams: { widgetId: string },
    override readonly query: Record<string, string | number | string[] | undefined> = {},
  ) {
    super();
  }
}

class CreateWidgetRequest extends ApiRequest<{ id: string }> {
  readonly method = "POST";
  readonly path = "/widgets";

  constructor(override readonly body: { name: string }) {
    super();
  }
}

class UploadWidgetRequest extends ApiRequest<{ id: string }> {
  readonly method = "POST";
  readonly path = "/widgets/upload";
  override readonly bodyType = "MULTIPART";

  constructor(override readonly body: { name: string; archive: Blob }) {
    super();
  }
}

class EchoRequest extends ApiRequest<string> {
  readonly method = "POST";
  readonly path = "/echo";
  override readonly responseType = "TEXT";
  override readonly bodyType = "TEXT";

  constructor(override readonly body: string) {
    super();
  }
}

class WatchTextRequest extends ApiStreamRequest<string> {
  readonly method = "GET";
  readonly path = "/echo/stream";
  override readonly responseType = "TEXT";
}

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status });
}

type RecordedCall = { url: string; init: RequestInit | undefined };

function recordingFetch(makeResponse: () => Response) {
  const calls: RecordedCall[] = [];
  const fetchStub = (async (input: RequestInfo | URL, init?: RequestInit) => {
    calls.push({ url: String(input), init });
    return makeResponse();
  }) as typeof fetch;
  return { calls, fetchStub };
}

function createTestClient(fetch: typeof globalThis.fetch, baseUrl = "http://api.test") {
  return createApiClient({ baseUrl, streamHeartbeatSeconds: STREAM_HEARTBEAT_SECONDS, fetch });
}

describe("ApiClient fetch binding", () => {
  it("calls fetch with a safe receiver (browsers throw Illegal invocation otherwise)", async () => {
    const strictFetch = function (this: unknown) {
      if (this !== undefined && this !== globalThis) {
        throw new TypeError("Illegal invocation");
      }
      return Promise.resolve(jsonResponse(200, { id: "w1" }));
    };

    const client = createTestClient(strictFetch);
    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result.ok).toBe(true);
  });
});

describe("ApiClient.send", () => {
  it("returns ok with the parsed body on success", async () => {
    const { fetchStub } = recordingFetch(() => jsonResponse(200, { id: "w1" }));
    const client = createTestClient(fetchStub);

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toEqual({ ok: true, data: { id: "w1" } });
  });

  it("returns the API error body when it matches the error shape", async () => {
    const { fetchStub } = recordingFetch(() =>
      jsonResponse(418, { code: "TEAPOT", message: "short and stout" }),
    );
    const client = createTestClient(fetchStub);

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toEqual({
      ok: false,
      error: { code: "TEAPOT", message: "short and stout" },
    });
  });

  it("falls back to CLIENT_ERROR when the error body is not JSON", async () => {
    const { fetchStub } = recordingFetch(() => new Response("boom", { status: 500 }));
    const client = createTestClient(fetchStub);

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toEqual({
      ok: false,
      error: { code: "CLIENT_ERROR", message: "Request failed with status 500" },
    });
  });

  it("falls back to CLIENT_ERROR when the error body has the wrong shape", async () => {
    const { fetchStub } = recordingFetch(() => jsonResponse(500, { oops: true }));
    const client = createTestClient(fetchStub);

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toEqual({
      ok: false,
      error: { code: "CLIENT_ERROR", message: "Request failed with status 500" },
    });
  });

  it("returns CLIENT_ERROR when the server can't be reached", async () => {
    const client = createTestClient(() => Promise.reject(new TypeError("Failed to fetch")));

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toEqual({
      ok: false,
      error: { code: "CLIENT_ERROR", message: "TypeError: Failed to fetch" },
    });
  });

  it("returns CLIENT_ERROR when a successful body is not JSON", async () => {
    const { fetchStub } = recordingFetch(() => new Response("<html>", { status: 200 }));
    const client = createTestClient(fetchStub);

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toMatchObject({ ok: false, error: { code: "CLIENT_ERROR" } });
  });

  it("accepts an empty body on success", async () => {
    const { fetchStub } = recordingFetch(() => new Response(null, { status: 204 }));
    const client = createTestClient(fetchStub);

    const result = await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(result).toEqual({ ok: true, data: undefined });
  });

  it.each(["hello", "", "42"])("returns text as it is: '%s'", async (text) => {
    const { fetchStub } = recordingFetch(() => new Response(text));

    const result = await createTestClient(fetchStub).send(new EchoRequest("hi"));

    expect(result).toEqual({ ok: true, data: text });
  });
});

describe("ApiClient request building", () => {
  it("substitutes and URL-encodes path params", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub);

    await client.send(new GetWidgetRequest({ widgetId: "a b/c" }));

    expect(calls[0]?.url).toBe("http://api.test/widgets/a%20b%2Fc");
  });

  it.each([".", ".."])("refuses the path param '%s', which would reach another endpoint", async (widgetId) => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));

    const result = await createTestClient(fetchStub).send(new GetWidgetRequest({ widgetId }));

    expect(result).toMatchObject({ ok: false, error: { code: "CLIENT_ERROR" } });
    expect(calls).toEqual([]);
  });

  it("keeps dots inside a path param", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));

    await createTestClient(fetchStub).send(new GetWidgetRequest({ widgetId: "v1..2.txt" }));

    expect(calls[0]?.url).toBe("http://api.test/widgets/v1..2.txt");
  });

  it("builds a query string, dropping undefined values and encoding the rest", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub);

    await client.send(
      new GetWidgetRequest({ widgetId: "w1" }, { page: 2, label: "a b", skip: undefined }),
    );

    expect(calls[0]?.url).toBe("http://api.test/widgets/w1?page=2&label=a+b");
  });

  it.each([
    { tags: ["a b", "c&d"], expected: "tags=a+b&tags=c%26d" },
    { tags: [], expected: "tags=" },
  ])("repeats a query param for each item in a list: $tags", async ({ tags, expected }) => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));

    await createTestClient(fetchStub).send(new GetWidgetRequest({ widgetId: "w1" }, { tags }));

    expect(calls[0]?.url).toBe(`http://api.test/widgets/w1?${expected}`);
  });

  it("trims trailing slashes from the base URL", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub, "http://api.test//");

    await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(calls[0]?.url).toBe("http://api.test/widgets/w1");
  });

  it("sends JSON bodies with the content type header", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub);

    await client.send(new CreateWidgetRequest({ name: "w" }));

    expect(calls[0]?.init?.method).toBe("POST");
    expect(calls[0]?.init?.body).toBe(JSON.stringify({ name: "w" }));
    expect(calls[0]?.init?.headers).toEqual({ "Content-Type": "application/json" });
  });

  it("sends text bodies as they are, leaving the content type to fetch", async () => {
    const { calls, fetchStub } = recordingFetch(() => new Response(""));

    await createTestClient(fetchStub).send(new EchoRequest("hi"));

    expect(calls[0]?.init?.body).toBe("hi");
    expect(calls[0]?.init?.headers).toEqual({});
  });

  it("sends multipart bodies as FormData without setting the content type boundary", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub);
    const archive = new Blob(["zip"], { type: "application/zip" });

    await client.send(new UploadWidgetRequest({ name: "app", archive }));

    expect(calls[0]?.init?.headers).toEqual({});
    expect(calls[0]?.init?.body).toBeInstanceOf(FormData);
    const body = calls[0]?.init?.body as FormData;
    expect(body.get("name")).toBe("app");
    expect(body.get("archive")).toBeInstanceOf(Blob);
  });

  it("omits body and content type for body-less requests", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub);

    await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(calls[0]?.init?.body).toBeNull();
    expect(calls[0]?.init?.headers).toEqual({});
  });

  it("sends the session cookie", async () => {
    const { calls, fetchStub } = recordingFetch(() => jsonResponse(200, {}));
    const client = createTestClient(fetchStub);

    await client.send(new GetWidgetRequest({ widgetId: "w1" }));

    expect(calls[0]?.init?.credentials).toBe("include");
  });
});

class WatchWidgetRequest extends ApiStreamRequest<{ id: string }> {
  readonly method = "GET";
  readonly path = "/widgets/{widgetId}/stream";

  constructor(override readonly pathParams: { widgetId: string }) {
    super();
  }
}

function streamResponse(...chunks: string[]): Response {
  const body = new ReadableStream<string>({
    start(controller) {
      chunks.forEach((chunk) => controller.enqueue(chunk));
      controller.close();
    },
  });
  return new Response(body.pipeThrough(new TextEncoderStream()));
}

async function watchWidget(fetch: typeof globalThis.fetch, signal = new AbortController().signal) {
  const states: { id: string }[] = [];
  const error = await createTestClient(fetch).openStream(
    new WatchWidgetRequest({ widgetId: "w1" }),
    { signal, onState: (state) => states.push(state) },
  );
  return { states, error };
}

describe("ApiClient.openStream", () => {
  it("passes on each state, also when it arrives in pieces", async () => {
    const { calls, fetchStub } = recordingFetch(() =>
      streamResponse('data: {"id":"w1"}\n\nda', 'ta: {"id":', '"w2"}\n\n'),
    );

    const { states } = await watchWidget(fetchStub);

    expect(states).toEqual([{ id: "w1" }, { id: "w2" }]);
    expect(calls[0]?.url).toBe("http://api.test/widgets/w1/stream");
    expect(calls[0]?.init?.credentials).toBe("include");
  });

  it("passes on text states as they are", async () => {
    const { fetchStub } = recordingFetch(() => streamResponse("data: one\n\ndata: 2\n\n"));
    const states: string[] = [];

    await createTestClient(fetchStub).openStream(new WatchTextRequest(), {
      signal: new AbortController().signal,
      onState: (state) => states.push(state),
    });

    expect(states).toEqual(["one", "2"]);
  });

  it("ignores heartbeats", async () => {
    const { fetchStub } = recordingFetch(() => streamResponse(":heartbeat\n\n"));

    const { states } = await watchWidget(fetchStub);

    expect(states).toEqual([]);
  });

  it("resolves with CLIENT_ERROR when the connection ends", async () => {
    const { fetchStub } = recordingFetch(() => streamResponse('data: {"id":"w1"}\n\n'));

    const { error } = await watchWidget(fetchStub);

    expect(error).toEqual({ code: "CLIENT_ERROR", message: "The stream ended" });
  });

  it("resolves with the API error when the server refuses the stream", async () => {
    const refusal = { code: "UNAUTHENTICATED", message: "Not authenticated", params: {} };
    const { fetchStub } = recordingFetch(() => jsonResponse(401, refusal));

    const { error } = await watchWidget(fetchStub);

    expect(error).toEqual(refusal);
  });

  it("closes the connection when the caller aborts", async () => {
    const caller = new AbortController();
    const { calls, fetchStub } = recordingFetch(() => streamResponse());

    await watchWidget(fetchStub, caller.signal);
    caller.abort();

    expect(calls[0]?.init?.signal?.aborted).toBe(true);
  });

  it("keeps a connection open until its heartbeats stop", async () => {
    vi.useFakeTimers();
    try {
      const heartbeatMs = STREAM_HEARTBEAT_SECONDS * 1000;
      let heartbeats: ReturnType<typeof setInterval> | undefined;
      const { calls, fetchStub } = recordingFetch(() => {
        const body = new ReadableStream<string>({
          start(controller) {
            heartbeats = setInterval(() => controller.enqueue(":heartbeat\n\n"), heartbeatMs);
            calls[0]?.init?.signal?.addEventListener("abort", () => controller.error(new Error("aborted")));
          },
        });
        return new Response(body.pipeThrough(new TextEncoderStream()));
      });
      const watching = watchWidget(fetchStub);

      await vi.advanceTimersByTimeAsync(10 * heartbeatMs);
      expect(calls[0]?.init?.signal?.aborted).toBe(false);

      clearInterval(heartbeats);
      await vi.advanceTimersByTimeAsync(3 * heartbeatMs);
      expect((await watching).error.code).toBe("CLIENT_ERROR");
    } finally {
      vi.useRealTimers();
    }
  });
});
