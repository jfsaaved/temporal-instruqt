// ABOUTME: Challenge 2 - the agent proposes an irreversible action and stops until a human approves.
// The pause is a Workflow.await inside the bookTrip tool; the approval is a Signal; the booking is an Activity.
package io.temporal.workshop.challenge2;

import io.temporal.workflow.Workflow;
import io.temporal.workshop.shared.AgentLoop;
import io.temporal.workshop.shared.Tool;
import io.temporal.workshop.shared.Tool.Param;
import io.temporal.workshop.shared.ToolCall;
import io.temporal.workshop.shared.WeatherActivities;
import io.temporal.workshop.shared.WeatherTools;
import java.util.ArrayList;
import java.util.List;

public class TripApprovalWorkflowImpl implements TripApprovalWorkflow {

    private static final String INSTRUCTIONS =
            """
            You are a travel assistant. Use the weather tools to check conditions at the
            destination, then call bookTrip to reserve the trip. Never claim a trip is
            booked unless the bookTrip tool has returned a confirmation.
            Answer in plain text.
            """;

    private static final Tool BOOK_TRIP = Tool.of(
            "bookTrip",
            "Reserve a trip. Spends the user's money, so a human must approve it first.",
            Param.string("destination", "City to travel to."),
            Param.string("departureDate", "Departure date as YYYY-MM-DD."));

    private final WeatherActivities weather = Workflow.newActivityStub(WeatherActivities.class, AgentLoop.TOOL_OPTIONS);
    private final BookingActivities booking = Workflow.newActivityStub(BookingActivities.class, AgentLoop.TOOL_OPTIONS);

    private Proposal proposal;
    private boolean approved;

    @Override
    public String plan(String question) {
        List<Tool> tools = new ArrayList<>(WeatherTools.DEFINITIONS);
        tools.add(BOOK_TRIP);
        return AgentLoop.run(INSTRUCTIONS, question, tools, this::runTool);
    }

    private String runTool(ToolCall call) {
        return switch (call.name()) {
            case "bookTrip" -> bookTrip(call.string("destination"), call.string("departureDate"));
            default -> WeatherTools.run(weather, call);
        };
    }

    private String bookTrip(String destination, String departureDate) {
        proposal = new Proposal(destination, departureDate);

        // TODO 4: Nothing here waits for the human. Make the Workflow wait until `approved` is
        // true before it books anything.
        //
        // Use Workflow.await, which takes a condition as a lambda and returns once the condition
        // is true. `approved` is set by the approve() Signal handler at the bottom of this class.
        //
        // Workflow.await is not a sleeping thread. The Worker moves on to other work and the
        // state lives on the Temporal server, so the Workflow can wait for days at no cost.

        // The side effect is an Activity, so it runs once and is recorded.
        return booking.bookTrip(destination, departureDate);
    }

    @Override
    public Proposal pendingProposal() {
        return approved ? null : proposal;
    }

    @Override
    public void approve() {
        approved = true;
    }
}
