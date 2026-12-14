package scheduler;

import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

public class PriorityPreemptiveScheduler implements Scheduler {
    @Override
    public String getName() { return "Priority Scheduling (Preemptive)"; }

    @Override
    public SimulationResult schedule(List<PCB> processes, SchedulerConfig config) {
        List<PCB> sorted = SchedulerUtils.prepareProcesses(processes);
        // Lower integer = higher priority
        PriorityQueue<PCB> readyQueue = new PriorityQueue<>(SchedulerUtils.orderBy(PCB::getPriority));
        List<PCB> completed = new ArrayList<>();
        List<String> ticks = new ArrayList<>();
        int time = 0, nextArrival = 0;
        PCB current = null;

        while (completed.size() < sorted.size()) {
            nextArrival = SchedulerUtils.enqueueArrivals(sorted, nextArrival, time, readyQueue);
            // Preempt only if a ready process has STRICTLY smaller priority number
            if (current != null && !readyQueue.isEmpty()
                    && readyQueue.peek().getPriority() < current.getPriority()) {
                readyQueue.offer(current);
                current = readyQueue.poll();
            }
            if (current == null && !readyQueue.isEmpty()) {
                current = readyQueue.poll();
            }
            current = SchedulerUtils.executeOneTick(current, time, ticks, completed);
            time++;
        }
        return SchedulerUtils.buildResult(getName(), completed, ticks);
    }
}
