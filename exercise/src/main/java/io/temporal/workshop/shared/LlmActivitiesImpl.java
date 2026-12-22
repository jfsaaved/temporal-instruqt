// ABOUTME: Calls an OpenAI-compatible Chat Completions endpoint. Runs in the Worker, never in a Workflow.
// Credentials and model come from the environment; the lab injects them at runtime.
package io.temporal.workshop.shared;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.temporal.failure.ApplicationFailure;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * One model turn per call. There is deliberately no retry loop in here: a failed call throws, the
 * Activity fails, and Temporal retries it according to the Activity's retry policy - where you can
 * see every attempt.
 */
public class LlmActivitiesImpl implements LlmActivities {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String apiKey;
    private final String baseUrl;
    private final String model;

    public LlmActivitiesImpl() {
        apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OPENAI_API_KEY is not set. The lab injects it at runtime; export it before starting.");
        }
        baseUrl = env("OPENAI_BASE_URL", "https://api.openai.com/v1").replaceAll("/+$", "");
        model = env("OPENAI_MODEL", "gpt-6-luna");
    }

    @Override
    public ModelReply callModel(ModelRequest request) {
        HttpResponse<String> response;
        try {
            response = http.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                            .timeout(Duration.ofSeconds(90))
                            .header("Authorization", "Bearer " + apiKey)
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(toWire(request))))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Model API unreachable: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Model call interrupted", e);
        }

        int status = response.statusCode();
        if (status == 429 || status >= 500) {
            // Rate limited or the provider is having a bad day. Throwing fails this attempt,
            // and Temporal tries again after a backoff.
            throw new IllegalStateException("Model API responded " + status + ": " + abbreviate(response.body()));
        }
        if (status / 100 != 2) {
            // A bad key or a malformed request fails the same way every time. Retrying only
            // wastes money, so tell Temporal not to.
            throw ApplicationFailure.newNonRetryableFailure(
                    "Model API rejected the request with " + status + ": " + abbreviate(response.body()),
                    "ModelRequestRejected");
        }

        try {
            return fromWire(JSON.readTree(response.body()));
        } catch (IOException e) {
            throw new IllegalStateException("Model API returned something that is not JSON: " + abbreviate(response.body()), e);
        }
    }

    private ObjectNode toWire(ModelRequest request) {
        ObjectNode body = JSON.createObjectNode().put("model", model);
        // The models this workshop targets accept tools on Chat Completions only with reasoning off.
        body.put("reasoning_effort", "none");

        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", request.instructions());
        for (ChatMessage message : request.messages()) {
            ObjectNode wire = messages.addObject().put("role", message.role()).put("content", message.content());
            if (message.toolCallId() != null) {
                wire.put("tool_call_id", message.toolCallId());
            }
            if (message.toolCalls() != null && !message.toolCalls().isEmpty()) {
                ArrayNode calls = wire.putArray("tool_calls");
                for (ToolCall call : message.toolCalls()) {
                    calls.addObject()
                            .put("id", call.id())
                            .put("type", "function")
                            .putObject("function")
                            .put("name", call.name())
                            .put("arguments", call.arguments());
                }
            }
        }

        if (!request.tools().isEmpty()) {
            ArrayNode tools = body.putArray("tools");
            for (Tool tool : request.tools()) {
                ObjectNode function = tools.addObject().put("type", "function").putObject("function");
                function.put("name", tool.name()).put("description", tool.description());
                ObjectNode schema = function.putObject("parameters").put("type", "object");
                ObjectNode properties = schema.putObject("properties");
                ArrayNode required = schema.putArray("required");
                for (Tool.Param param : tool.parameters()) {
                    properties.putObject(param.name()).put("type", param.type()).put("description", param.description());
                    required.add(param.name());
                }
            }
        }
        return body;
    }

    private static ModelReply fromWire(JsonNode body) {
        JsonNode message = body.path("choices").path(0).path("message");
        if (message.isMissingNode()) {
            throw new IllegalStateException("Model API reply has no message: " + abbreviate(body.toString()));
        }
        List<ToolCall> calls = new ArrayList<>();
        for (JsonNode call : message.path("tool_calls")) {
            calls.add(new ToolCall(
                    call.path("id").asText(),
                    call.path("function").path("name").asText(),
                    call.path("function").path("arguments").asText()));
        }
        String text = message.path("content").isTextual() ? message.path("content").asText() : null;
        return new ModelReply(text, List.copyOf(calls));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String abbreviate(String text) {
        return text == null || text.length() <= 500 ? String.valueOf(text) : text.substring(0, 500) + "...";
    }
}
