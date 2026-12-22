// ABOUTME: The model call, as a Temporal Activity. Workflow code asks the model through this
// interface, so every model turn is run by a Worker and recorded in Event History.
package io.temporal.workshop.shared;

import io.temporal.activity.ActivityInterface;
import java.util.List;

@ActivityInterface
public interface LlmActivities {

    /** Everything the model needs for one turn: who it is, the conversation so far, and its tools. */
    record ModelRequest(String instructions, List<ChatMessage> messages, List<Tool> tools) {}

    /**
     * What the model said. Either {@code toolCalls} is empty and {@code text} is its answer, or it
     * lists the tools the model wants run before it answers.
     */
    record ModelReply(String text, List<ToolCall> toolCalls) {}

    ModelReply callModel(ModelRequest request);
}
