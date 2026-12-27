import { EventSourceParserStream } from "eventsource-parser/stream";

type ParamValue = string | number | boolean;
type QueryValue = ParamValue | readonly ParamValue[];

export type ClientError = {
  code: "CLIENT_ERROR";
  message: string;
};

type ErrorShape = {
  code: string;
  message: string;
};

export type Result<TData, TError extends ErrorShape> =
  | { ok: true; data: TData }
  | { ok: false; error: TError | ClientError };

export abstract class HttpRequest {
  abstract readonly method: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  abstract readonly path: string;
  readonly pathParams: Record<string, ParamValue> = {};
  readonly query: Record<string, QueryValue | undefined> = {};
  readonly responseType: "JSON" | "TEXT" = "JSON";
}

export abstract class ApiRequest<TResponse> extends HttpRequest {
  readonly body?: unknown;
  readonly bodyType: "JSON" | "TEXT" | "MULTIPART" = "JSON";
  // Never set: it carries the response type for RequestResponse to read
  declare protected readonly response: TResponse;
}

export type RequestResponse<TRequest> = TRequest extends ApiRequest<infer TResponse> ? TResponse : never;

export abstract class ApiStreamRequest<TState> extends HttpRequest {
  abstract override readonly method: "GET";
  declare protected readonly state: TState;
}

export type StreamState<TRequest> = TRequest extends ApiStreamRequest<infer TState> ? TState : never;

type StreamOptions<TState> = {
  signal: AbortSignal;
  onState: (state: TState) => void;
};

type ApiClientConfig = {
  baseUrl: string;
  // How often the server sends something on an open stream, even when its state doesn't change
  streamHeartbeatSeconds: number;
  fetch?: typeof fetch;
};

export function createApiClient<TError extends ErrorShape>({
  baseUrl,
  streamHeartbeatSeconds,
  fetch = globalThis.fetch,
}: ApiClientConfig) {
  const origin = baseUrl.replace(/\/+$/, "");
  const maxSilenceMs = 2 * streamHeartbeatSeconds * 1000;

  function fetchResponse(request: HttpRequest, options: RequestInit): Promise<Response> {
    return fetch(origin + buildRequestPath(request), { ...options, method: request.method, credentials: "include" });
  }

  async function send<TRequest extends ApiRequest<unknown>>(
    request: TRequest,
  ): Promise<Result<RequestResponse<TRequest>, TError>> {
    const body = buildRequestBody(request);

    try {
      const response = await fetchResponse(request, {
        headers: body !== null && request.bodyType === "JSON" ? { "Content-Type": "application/json" } : {},
        body,
      });
      if (!response.ok) {
        return { ok: false, error: await readError(response) };
      }

      return { ok: true, data: parseResponse(request, await response.text()) };
    } catch (error) {
      return { ok: false, error: createClientError(String(error)) };
    }
  }

  // A stream never finishes by itself, so this resolves with why the connection ended. Opening it again is the caller's.
  async function openStream<TRequest extends ApiStreamRequest<unknown>>(
    request: TRequest,
    { signal, onState }: StreamOptions<StreamState<TRequest>>,
  ): Promise<TError | ClientError> {
    const silence = new AbortController();
    let silenceTimer = setTimeout(() => silence.abort(), maxSilenceMs);
    const heartbeatMonitor = new TransformStream<string, string>({
      transform(chunk, controller) {
        clearTimeout(silenceTimer);
        silenceTimer = setTimeout(() => silence.abort(), maxSilenceMs);
        controller.enqueue(chunk);
      },
    });

    try {
      const response = await fetchResponse(request, { signal: AbortSignal.any([signal, silence.signal]) });
      if (!response.ok || response.body === null) {
        return await readError(response);
      }

      const events = response.body
        .pipeThrough(new TextDecoderStream())
        .pipeThrough(heartbeatMonitor)
        .pipeThrough(new EventSourceParserStream())
        .getReader();
      for (let event = await events.read(); !event.done; event = await events.read()) {
        onState(parseResponse(request, event.value.data));
      }

      return createClientError("The stream ended");
    } catch (error) {
      return createClientError(String(error));
    } finally {
      clearTimeout(silenceTimer);
    }
  }

  return { send, openStream };
}

function buildRequestPath(request: HttpRequest): string {
  let path = request.path;
  for (const [name, value] of Object.entries(request.pathParams)) {
    path = path.replace(`{${name}}`, encodeURIComponent(value));
  }

  // fetch resolves these, encoded or not, so the request would go to another endpoint
  if (path.split("/").some((segment) => segment === "." || segment === "..")) {
    throw new TypeError(`Path params can't make a "." or "..": ${path}`);
  }

  const query = new URLSearchParams();
  for (const [name, value] of Object.entries(request.query)) {
    if (Array.isArray(value) && value.length > 0) {
      value.forEach((item) => query.append(name, String(item)));
    } else if (value !== undefined) {
      // An empty list becomes an empty value, which Spring reads as an empty list
      query.set(name, String(value));
    }
  }

  return query.size > 0 ? `${path}?${query}` : path;
}

function buildRequestBody(request: ApiRequest<unknown>): string | FormData | null {
  if (request.body === undefined) {
    return null;
  }

  switch (request.bodyType) {
    case "JSON":
      return JSON.stringify(request.body);
    case "TEXT":
      return String(request.body);
    case "MULTIPART":
      return buildFormData(request.body);
  }
}

function parseResponse(request: HttpRequest, text: string) {
  if (request.responseType === "TEXT") {
    return text;
  }

  return text === "" ? undefined : JSON.parse(text);
}

function buildFormData(body: unknown): FormData {
  const form = new FormData();
  for (const [name, value] of Object.entries(body ?? {})) {
    if (value instanceof Blob) {
      form.append(name, value);
    } else if (typeof value === "object" && value !== null) {
      throw new TypeError(`Unsupported multipart field: ${name}`);
    } else if (value !== null && value !== undefined) {
      form.append(name, String(value));
    }
  }

  return form;
}

async function readError<TError extends ErrorShape>(response: Response): Promise<TError | ClientError> {
  return parseError<TError>(await response.text()) ?? createClientError(`Request failed with status ${response.status}`);
}

function parseError<TError extends ErrorShape>(text: string): TError | null {
  try {
    const error: unknown = JSON.parse(text);
    return isServerError<TError>(error) ? error : null;
  } catch {
    return null;
  }
}

function isServerError<TError extends ErrorShape>(error: unknown): error is TError {
  return (
    typeof error === "object" &&
    error !== null &&
    "code" in error &&
    typeof error.code === "string" &&
    "message" in error &&
    typeof error.message === "string"
  );
}

function createClientError(message: string): ClientError {
  return { code: "CLIENT_ERROR", message };
}
