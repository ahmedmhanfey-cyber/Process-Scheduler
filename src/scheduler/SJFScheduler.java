package scheduler;

import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

public class SJFScheduler implements Scheduler {
    @Override
    public String getName() { return "Shortest Job First (SJF - Non-Preemptive)"; }

    @Override
    public SimulationResult schedule(List<PCB> processes, SchedulerConfig config) {
        List<PCB> sorted = SchedulerUtils.prepareProcesses(processes);
        PriorityQueue<PCB> readyQueue = new PriorityQueue<>(SchedulerUtils.orderBy(PCB::getBurstTime));
        List<PCB> completed = new ArrayList<>();
        List<String> ticks = new ArrayList<>();
        int time = 0, nextArrival = 0;
        PCB current = null;

        while (completed.size() < sorted.size()) {
            nextArrival = SchedulerUtils.enqueueArrivals(sorted, nextArrival, time, readyQueue);
            // Non-preemptive: shortest burst runs to completion once started
            if (current == null && !readyQueue.isEmpty()) {
                current = readyQueue.poll();
            }
            current = SchedulerUtils.executeOneTick(current, time, ticks, completed);
            time++;
        }
        return SchedulerUtils.buildResult(getName(), completed, ticks);
    }
}
