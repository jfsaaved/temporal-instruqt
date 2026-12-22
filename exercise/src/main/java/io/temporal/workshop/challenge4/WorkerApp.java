// ABOUTME: Challenge 4 Workers - orchestrator plus the Java weather specialist.
// No travel Activities and no Nexus handler here: that specialist is a separate Python Worker.
package io.temporal.workshop.challenge4;

import io.temporal.client.WorkflowClient;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import io.temporal.workshop.shared.LlmActivitiesImpl;
import io.temporal.workshop.shared.TemporalConnection;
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

        Worker specialists = factory.newWorker(WeatherSpecialistWorkflow.TASK_QUEUE);
        specialists.registerWorkflowImplementationTypes(WeatherSpecialistWorkflow.Impl.class);
        specialists.registerActivitiesImplementations(llm, new WeatherActivitiesImpl());

        factory.start();
        System.out.println("Challenge 4 Workers polling " + TriageAgentWorkflow.TASK_QUEUE
                + " and " + WeatherSpecialistWorkflow.TASK_QUEUE);
        System.out.println("The travel specialist runs in python-travel-planner/ - start it separately.");
    }
}
