// ABOUTME: A fake model Activity that replays a fixed script of replies, so tests need no LLM.
// Each call returns the next scripted reply - a tool call or final text - and records the request.
package io.temporal.workshop;

import io.temporal.workshop.shared.LlmActivities;
import io.temporal.workshop.shared.ToolCall;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ScriptedLlm implements LlmActivities {

    private final ConcurrentLinkedQueue<ModelReply> script = new ConcurrentLinkedQueue<>();
    private final List<ModelRequest> requests = new ArrayList<>();

    public ScriptedLlm callTool(String toolName, String argumentsJson) {
        script.add(new ModelReply(null, List.of(new ToolCall("call-" + script.size(), toolName, argumentsJson))));
        return this;
    }

    public ScriptedLlm answer(String text) {
        script.add(new ModelReply(text, List.of()));
        return this;
    }

    @Override
    public synchronized ModelReply callModel(ModelRequest request) {
        requests.add(request);
        ModelReply next = script.poll();
        if (next == null) {
            throw new IllegalStateException("ScriptedLlm ran out of replies after " + requests.size() + " calls");
        }
        return next;
    }

    public synchronized List<ModelRequest> requests() {
        return List.copyOf(requests);
    }

    /** The content of the last message in a request: the tool result the model just received. */
    public static String lastMessage(ModelRequest request) {
        return request.messages().get(request.messages().size() - 1).content();
    }
}
