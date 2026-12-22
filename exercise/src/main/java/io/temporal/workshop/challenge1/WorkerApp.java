// ABOUTME: Challenge 1 Worker - hosts the agent Workflow, the model Activity and the weather Activities.
// A Workflow can only schedule an Activity that some Worker has registered.
package io.temporal.workshop.challenge1;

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
        Worker worker = factory.newWorker(WeatherAgentWorkflow.TASK_QUEUE);
        worker.registerWorkflowImplementationTypes(WeatherAgentWorkflowImpl.class);
        worker.registerActivitiesImplementations(new LlmActivitiesImpl());
        worker.registerActivitiesImplementations(new WeatherActivitiesImpl());


        factory.start();
        System.out.println("Challenge 1 Worker polling " + WeatherAgentWorkflow.TASK_QUEUE);
    }
}
