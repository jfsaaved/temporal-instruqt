// ABOUTME: Challenge 3 - a triage agent whose two tools are other agents, each its own Workflow Execution.
// Weather goes over a Child Workflow; travel goes over Nexus.
package io.temporal.workshop.challenge3;

import io.temporal.workflow.ChildWorkflowOptions;
import io.temporal.workflow.NexusOperationOptions;
import io.temporal.workflow.NexusServiceOptions;
import io.temporal.workflow.Workflow;
import io.temporal.workshop.shared.AgentLoop;
import io.temporal.workshop.shared.Tool;
import io.temporal.workshop.shared.Tool.Param;
import io.temporal.workshop.shared.ToolCall;
import java.time.Duration;
import java.util.List;

public class TriageAgentWorkflowImpl implements TriageAgentWorkflow {

    private static final String INSTRUCTIONS =
            """
            You are a triage assistant. You do not answer domain questions yourself; you
            route them to a specialist and then compose the reply.

            - askWeatherSpecialist: forecasts and current conditions anywhere in the world.
            - askTravelPlanner: destinations, countries, what to know before visiting.

            A question can need both. Call each relevant specialist with the full question
            in plain English, then combine what they say into one short answer.
            """;

    private static final List<Tool> TOOLS = List.of(
            Tool.of("askWeatherSpecialist",
                    "Delegate a weather question to the weather specialist. Pass the full question in plain English.",
                    Param.string("question", "The weather question, in plain English")),
            Tool.of("askTravelPlanner",
                    "Delegate a destination or country question to the travel specialist. Pass the full question in plain English.",
                    Param.string("question", "The travel question, in plain English")));

    @Override
    public String ask(String question) {
        return AgentLoop.run(INSTRUCTIONS, question, TOOLS, this::runTool);
    }

    /** To the model these are two tools like any other. Behind each one is a whole agent. */
    private String runTool(ToolCall call) {
        return switch (call.name()) {
            case "askWeatherSpecialist" -> askWeatherSpecialist(call.string("question"));
            case "askTravelPlanner" -> askTravelPlanner(call.string("question"));
            default -> "There is no tool called " + call.name() + ".";
        };
    }

    /**
     * A Child Workflow. It shows up in this Workflow's history as StartChildWorkflowExecution /
     * ChildWorkflowExecutionCompleted, and runs with its own history on the specialists' Task Queue.
     */
    private String askWeatherSpecialist(String question) {
        // TODO 6: Run SpecialistWorkflows.WeatherSpecialistWorkflow as a Child Workflow, pass it
        // the question, and return its answer.
        //
        // Workflow.newChildWorkflowStub works like Workflow.newActivityStub: give it the
        // Workflow interface and an options object, then call the Workflow method on the stub.
        // Build the options with ChildWorkflowOptions.newBuilder() and set:
        //   - a Workflow ID: "askWeatherSpecialist-" plus Workflow.randomUUID()
        //   - the Task Queue: SpecialistWorkflows.TASK_QUEUE
        //   - an execution timeout: Duration.ofMinutes(5)
        //
        // Workflow.randomUUID(), not UUID.randomUUID(): Workflow code must produce the same
        // values when it is replayed, and a fresh random UUID would not.
        throw new UnsupportedOperationException("TODO 6: run WeatherSpecialistWorkflow as a Child Workflow.");
    }

    /** A Nexus Operation. It shows up in this Workflow's history as NexusOperationScheduled / Completed. */
    private String askTravelPlanner(String question) {
        // TODO 7: Ask the travel specialist over Nexus and return its answer.
        //
        // Workflow.newNexusServiceStub is the Nexus version of the stub in TODO 6: give it the
        // service interface, TravelPlannerService, and an options object. Build the options with
        // NexusServiceOptions.newBuilder() and set:
        //   - the endpoint: TravelPlannerService.ENDPOINT
        //   - operation options with a schedule-to-close timeout of Duration.ofMinutes(5)
        //     (NexusOperationOptions.newBuilder())
        // Then call askTravelPlanner on the stub with an AskRequest, and return the answer field
        // of the AskResponse.
        //
        // Compare this with TODO 6. There you named a Workflow type and a Task Queue. Here you
        // name only an endpoint and an operation - which is what lets challenge 4 put a
        // different language behind it.
        throw new UnsupportedOperationException("TODO 7: call the travel specialist through a Nexus service stub.");
    }
}
