// ABOUTME: Challenge 3 Workers - one process, two Workers, two Task Queues.
// The split is the point: orchestrator and specialists are separately deployable.
package io.temporal.workshop.challenge3;

import io.temporal.client.WorkflowClient;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.temporal.workshop.shared.LlmActivitiesImpl;
import io.temporal.workshop.shared.TemporalConnection;
import io.temporal.workshop.shared.TravelActivitiesImpl;
import io.temporal.workshop.shared.WeatherActivitiesImpl;

public class WorkerApp {

    public static void main(String[] args) {
        WorkflowClient client = TemporalConnection.client(TemporalConnection.serviceStubs());
        WorkerFactory factory = WorkerFactory.newInstance(client);
        // Every agent calls the model from its own Task Queue, so both Workers host the model Activity.
        LlmActivitiesImpl llm = new LlmActivitiesImpl();

        Worker orchestrator = factory.newWorker(TriageAgentWorkflow.TASK_QUEUE);
        orchestrator.registerWorkflowImplementationTypes(TriageAgentWorkflowImpl.class);
        orchestrator.registerActivitiesImplementations(llm);

        // The specialist Worker owns the specialists' Activities and hosts the Nexus Service
        // handler. The endpoint the orchestrator addresses resolves to this Task Queue.
        Worker specialists = factory.newWorker(SpecialistWorkflows.TASK_QUEUE);
        specialists.registerWorkflowImplementationTypes(
                SpecialistWorkflows.WeatherSpecialistWorkflowImpl.class,
                SpecialistWorkflows.TravelSpecialistWorkflowImpl.class);
        specialists.registerActivitiesImplementations(llm, new WeatherActivitiesImpl(), new TravelActivitiesImpl());
        specialists.registerNexusServiceImplementation(new TravelPlannerServiceImpl());

        factory.start();
        System.out.println("Challenge 3 Workers polling " + TriageAgentWorkflow.TASK_QUEUE
                + " and " + SpecialistWorkflows.TASK_QUEUE);
    }
}
