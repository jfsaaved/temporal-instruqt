// ABOUTME: A tool call the model asked for: which tool, and its arguments as a JSON object.
// The argument helpers parse that JSON; they are deterministic, so Workflow code may use them.
package io.temporal.workshop.shared;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public record ToolCall(String id, String name, String arguments) {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** A string argument, e.g. {@code call.string("city")}. */
    public String string(String key) {
        return argument(key).asText();
    }

    /** A numeric argument, e.g. {@code call.number("latitude")}. */
    public double number(String key) {
        return argument(key).asDouble();
    }

    private JsonNode argument(String key) {
        try {
            JsonNode value = JSON.readTree(arguments == null || arguments.isBlank() ? "{}" : arguments).get(key);
            if (value == null || value.isNull()) {
                throw new IllegalArgumentException(name + " was called without '" + key + "'");
            }
            return value;
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalArgumentException(name + " was called with arguments that are not JSON: " + arguments, e);
        }
    }
}
