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
        // The orchestrator names the specialist's Workflow type and its Task Queue.
        SpecialistWorkflows.WeatherSpecialistWorkflow specialist =
                Workflow.newChildWorkflowStub(
                        SpecialistWorkflows.WeatherSpecialistWorkflow.class,
                        ChildWorkflowOptions.newBuilder()
                                .setWorkflowId("askWeatherSpecialist-" + Workflow.randomUUID())
                                .setTaskQueue(SpecialistWorkflows.TASK_QUEUE)
                                .setWorkflowExecutionTimeout(Duration.ofMinutes(5))
                                .build());
        return specialist.ask(question);
    }

    /** A Nexus Operation. It shows up in this Workflow's history as NexusOperationScheduled / Completed. */
    private String askTravelPlanner(String question) {
        // The orchestrator names an endpoint and an operation. It does not know the Workflow
        // type, the Task Queue, or even the Namespace behind it - which is exactly what lets
        // challenge 4 swap the implementation language.
        TravelPlannerService planner =
                Workflow.newNexusServiceStub(
                        TravelPlannerService.class,
                        NexusServiceOptions.newBuilder()
                                .setEndpoint(TravelPlannerService.ENDPOINT)
                                .setOperationOptions(NexusOperationOptions.newBuilder()
                                        .setScheduleToCloseTimeout(Duration.ofMinutes(5))
                                        .build())
                                .build());
        return planner.askTravelPlanner(new TravelPlannerService.AskRequest(question)).answer();
    }
}
