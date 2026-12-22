// ABOUTME: Describes a tool to the model: its name, what it does, and the parameters it takes.
// The model only ever sees this description - never the Java method behind it.
package io.temporal.workshop.shared;

import java.util.List;

public record Tool(String name, String description, List<Param> parameters) {

    /** One parameter. {@code type} is a JSON Schema type: "string" or "number" here. */
    public record Param(String name, String type, String description) {

        public static Param string(String name, String description) {
            return new Param(name, "string", description);
        }

        public static Param number(String name, String description) {
            return new Param(name, "number", description);
        }
    }

    public static Tool of(String name, String description, Param... parameters) {
        return new Tool(name, description, List.of(parameters));
    }
}
