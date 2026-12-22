// ABOUTME: The Nexus contract for the travel specialist - service name, operation name, payload shapes.
// Caller and handler share this file today; challenge 4 keeps the contract and moves the handler to Python.
package io.temporal.workshop.challenge3;

import io.nexusrpc.Operation;
import io.nexusrpc.Service;

/**
 * A Nexus Service is a named, typed contract. Unlike a Child Workflow - which couples the caller
 * to the callee's Workflow type and Task Queue - the caller here knows only an endpoint name and
 * this interface.
 */
@Service(name = "TravelPlannerService")
public interface TravelPlannerService {

    /** Endpoint the orchestrator addresses. Maps to a Namespace + Task Queue at the server. */
    String ENDPOINT = "c3-travel-planner";

    /** What the orchestrator sends across the boundary. */
    record AskRequest(String question) {}

    /** What comes back. */
    record AskResponse(String answer) {}

    @Operation(name = "ask_travel_planner")
    AskResponse askTravelPlanner(AskRequest request);
}
