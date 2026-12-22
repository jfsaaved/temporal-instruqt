// ABOUTME: The travel specialist's Nexus Operation handler - the callee side of the contract.
// Registered on the specialist Worker; challenge 4 replaces it with a Python Worker.
package io.temporal.workshop.challenge3;

import io.nexusrpc.handler.OperationHandler;
import io.nexusrpc.handler.OperationImpl;
import io.nexusrpc.handler.ServiceImpl;
import io.temporal.client.WorkflowOptions;
import io.temporal.nexus.Nexus;
import io.temporal.nexus.WorkflowRunOperation;
import java.util.UUID;

@ServiceImpl(service = TravelPlannerService.class)
public class TravelPlannerServiceImpl {

    /**
     * A Workflow-run Operation: the Operation completes when the Workflow it started completes,
     * however long that takes. The caller's Workflow sees one NexusOperationScheduled /
     * NexusOperationCompleted pair.
     */
    @OperationImpl
    public OperationHandler<TravelPlannerService.AskRequest, TravelPlannerService.AskResponse> askTravelPlanner() {
        // TODO 8: Start the travel specialist's Workflow from this Operation.
        //
        // Return WorkflowRunOperation.fromWorkflowMethod(...). It takes a lambda,
        // (context, details, request) -> ..., that returns the Workflow method to start:
        //   1. get a WorkflowClient from Nexus.getOperationContext().getWorkflowClient()
        //   2. use its newWorkflowStub to make a stub for SpecialistWorkflows.TravelSpecialistWorkflow,
        //      with WorkflowOptions that set a Workflow ID: "travel-specialist-" plus UUID.randomUUID()
        //   3. return that stub's ask method as a method reference: stub::ask
        //
        // Temporal starts the Workflow with the request and completes the Operation when the
        // Workflow completes. This handler runs outside any Workflow, so UUID.randomUUID() is
        // fine here. The Task Queue defaults to the one this Operation was handled on.
        throw new UnsupportedOperationException("TODO 8: start TravelSpecialistWorkflow from this Nexus Operation.");
    }
}
