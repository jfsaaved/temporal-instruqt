// ABOUTME: Challenge 4 - the same Java orchestrator, with a Python specialist behind Nexus.
// Compared with challenge 3, only the endpoint the travel tool addresses has changed.
package io.temporal.workshop.challenge4;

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

    /** Still a Java Child Workflow - unchanged from challenge 3. */
    private String askWeatherSpecialist(String question) {
        WeatherSpecialistWorkflow specialist =
                Workflow.newChildWorkflowStub(
                        WeatherSpecialistWorkflow.class,
                        ChildWorkflowOptions.newBuilder()
                                .setWorkflowId("askWeatherSpecialist-" + Workflow.randomUUID())
                                .setTaskQueue(WeatherSpecialistWorkflow.TASK_QUEUE)
                                .setWorkflowExecutionTimeout(Duration.ofMinutes(5))
                                .build());
        return specialist.ask(question);
    }

    /** A Nexus Operation. It shows up in this Workflow's history as NexusOperationScheduled / Completed. */
    private String askTravelPlanner(String question) {
        // Identical in shape to challenge 3. The handler behind this endpoint is a Python Worker
        // running a Strands Agents SDK planner - the orchestrator cannot tell, and does not need to.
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
