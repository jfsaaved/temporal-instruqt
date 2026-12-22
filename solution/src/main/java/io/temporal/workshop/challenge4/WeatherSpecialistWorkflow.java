// ABOUTME: Challenge 4's weather specialist - still a Java Child Workflow, unchanged from challenge 3.
package io.temporal.workshop.challenge4;

import io.temporal.workflow.Workflow;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;
import io.temporal.workshop.shared.AgentLoop;
import io.temporal.workshop.shared.WeatherActivities;
import io.temporal.workshop.shared.WeatherTools;

@WorkflowInterface
public interface WeatherSpecialistWorkflow {

    /** The Java specialists' Task Queue. */
    String TASK_QUEUE = "c4-specialists-tq";

    @WorkflowMethod
    String ask(String question);

    class Impl implements WeatherSpecialistWorkflow {

        private static final String INSTRUCTIONS =
                """
                You are a weather forecasting specialist. Geocode a city before asking for its
                forecast, and use the caller's IP address when the user means "here".
                Answer concisely, in plain text.
                """;

        private final WeatherActivities weather =
                Workflow.newActivityStub(WeatherActivities.class, AgentLoop.TOOL_OPTIONS);

        @Override
        public String ask(String question) {
            return AgentLoop.run(INSTRUCTIONS, question, WeatherTools.DEFINITIONS, call -> WeatherTools.run(weather, call));
        }
    }
}
