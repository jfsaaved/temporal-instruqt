// ABOUTME: Challenge 1 - an agent loop in a Temporal Workflow. Every model call and every tool
// call goes through an Activity stub, so each one is an Activity in the Workflow's history.
package io.temporal.workshop.challenge1;

import io.temporal.workflow.Workflow;
import io.temporal.workshop.shared.AgentLoop;
import io.temporal.workshop.shared.ChatMessage;
import io.temporal.workshop.shared.LlmActivities;
import io.temporal.workshop.shared.LlmActivities.ModelReply;
import io.temporal.workshop.shared.LlmActivities.ModelRequest;
import io.temporal.workshop.shared.ToolCall;
import io.temporal.workshop.shared.WeatherActivities;
import io.temporal.workshop.shared.WeatherTools;
import java.util.ArrayList;
import java.util.List;

public class WeatherAgentWorkflowImpl implements WeatherAgentWorkflow {

    private static final String INSTRUCTIONS =
            """
            You are a helpful weather assistant. Use the provided tools whenever they would
            help you answer accurately - geocode a city before asking for its forecast, and
            fall back to the caller's IP address when the user says "here" or "where I am".
            When you have enough information, answer in plain text.
            """;

    // Activity stubs, not implementations. Calling a method on one does not run it here: it asks
    // Temporal to run that Activity on a Worker, records the result in history, and returns it.
    private final LlmActivities llm = Workflow.newActivityStub(LlmActivities.class, AgentLoop.MODEL_OPTIONS);
    private final WeatherActivities weather = Workflow.newActivityStub(WeatherActivities.class, AgentLoop.TOOL_OPTIONS);

    @Override
    public String ask(String question) {
        // The conversation so far. It lives in memory, but every entry in it came from the
        // question or an Activity result - so after a crash, replaying the history rebuilds it.
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.user(question));

        while (true) {
            ModelReply reply = askModel(messages);

            // No tool calls: the model has its answer.
            if (reply.toolCalls().isEmpty()) {
                return reply.text();
            }

            // Otherwise run each tool it asked for, add the results to the conversation, and go
            // around again so the model can read them.
            messages.add(ChatMessage.assistant(reply));
            for (ToolCall call : reply.toolCalls()) {
                messages.add(ChatMessage.toolResult(call, WeatherTools.run(weather, call)));
            }
        }
    }

    private ModelReply askModel(List<ChatMessage> messages) {
        return llm.callModel(new ModelRequest(INSTRUCTIONS, messages, WeatherTools.DEFINITIONS));
    }
}
