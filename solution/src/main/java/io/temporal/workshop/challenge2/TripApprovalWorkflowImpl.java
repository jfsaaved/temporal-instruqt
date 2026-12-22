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

        // The Workflow parks here. The Workflow Task completes, the Worker moves on to other
        // work, and the state lives on the Temporal server. Nothing polls and nothing is paid
        // for; the Worker could be replaced entirely and the run would still resume when the
        // Signal lands - mid-tool-call, with the conversation intact.
        Workflow.await(() -> approved);

        // Approved. The side effect is an Activity, so it runs once and is recorded.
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
