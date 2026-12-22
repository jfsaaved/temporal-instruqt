// ABOUTME: The agent loop from challenge 1, factored out so challenges 2-4 can reuse it.
// Ask the model; run the tools it asks for; repeat until it answers. Call it from Workflow code.
package io.temporal.workshop.shared;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.TemporalFailure;
import io.temporal.workflow.Workflow;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class AgentLoop {

    private AgentLoop() {}

    /** Model calls can be slow, and a provider outage is worth waiting out, so retry without limit. */
    public static final ActivityOptions MODEL_OPTIONS =
            ActivityOptions.newBuilder().setStartToCloseTimeout(Duration.ofMinutes(2)).build();

    /** A tool that has failed three times is reported to the model instead of retried forever. */
    public static final ActivityOptions TOOL_OPTIONS =
            ActivityOptions.newBuilder()
                    .setStartToCloseTimeout(Duration.ofSeconds(30))
                    .setRetryOptions(RetryOptions.newBuilder().setMaximumAttempts(3).build())
                    .build();

    /** Runs one tool call and returns its result as text for the model. */
    @FunctionalInterface
    public interface ToolRunner {
        String run(ToolCall call);
    }

    /**
     * The same loop as challenge 1's {@code WeatherAgentWorkflowImpl}, with one addition: when a
     * tool fails for good - an Activity out of retries, a failed Child Workflow, a rejected Nexus
     * Operation, or arguments the model got wrong - the failure goes back to the model as the
     * tool's result, and the model decides what to do about it. One broken tool does not end
     * the conversation.
     */
    public static String run(String instructions, String question, List<Tool> tools, ToolRunner runner) {
        LlmActivities llm = Workflow.newActivityStub(LlmActivities.class, MODEL_OPTIONS);

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.user(question));

        while (true) {
            LlmActivities.ModelReply reply = llm.callModel(new LlmActivities.ModelRequest(instructions, messages, tools));
            if (reply.toolCalls().isEmpty()) {
                return reply.text();
            }
            messages.add(ChatMessage.assistant(reply));
            for (ToolCall call : reply.toolCalls()) {
                String result;
                try {
                    result = runner.run(call);
                } catch (TemporalFailure | IllegalArgumentException e) {
                    result = "The " + call.name() + " tool failed: " + rootMessage(e);
                }
                messages.add(ChatMessage.toolResult(call, result));
            }
        }
    }

    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
    }
}
