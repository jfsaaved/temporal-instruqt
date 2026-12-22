// ABOUTME: One entry in an agent's conversation: the user's question, a model reply, or a tool result.
// Plain data, so a conversation can be passed to an Activity and recorded in Event History.
package io.temporal.workshop.shared;

import java.util.List;

/**
 * Mirrors the message shape of the OpenAI Chat Completions API, which {@link LlmActivitiesImpl}
 * translates it to. {@code toolCalls} is set only on an assistant message that asked for tools;
 * {@code toolCallId} only on the tool result answering one of them.
 */
public record ChatMessage(String role, String content, List<ToolCall> toolCalls, String toolCallId) {

    public static ChatMessage user(String content) {
        return new ChatMessage("user", content, List.of(), null);
    }

    /** The model's reply, added to the conversation so the model sees its own tool calls next turn. */
    public static ChatMessage assistant(LlmActivities.ModelReply reply) {
        return new ChatMessage("assistant", reply.text(), reply.toolCalls(), null);
    }

    /** The result of one tool call, matched to the call by its id. */
    public static ChatMessage toolResult(ToolCall call, String result) {
        return new ChatMessage("tool", result, List.of(), call.id());
    }
}
