package scheduler;

import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class SJFScheduler implements Scheduler {
    @Override
    public String getName() { return "Shortest Job First (SJF - Non-Preemptive)"; }

    @Override
    public SimulationResult schedule(List<PCB> processes, SchedulerConfig config) {
        List<PCB> sorted = SchedulerUtils.sortByArrivalThenOrder(SchedulerUtils.copyProcesses(processes));
        // Order by smallest burstTime, tie-break by arrivalTime then input order
        PriorityQueue<PCB> readyQueue = new PriorityQueue<>(new Comparator<PCB>() {
            @Override
            public int compare(PCB a, PCB b) {
                if (a.getBurstTime() != b.getBurstTime()) {
                    return Integer.compare(a.getBurstTime(), b.getBurstTime());
                }
                return SchedulerUtils.compareArrivalThenOrder(a, b);
            }
        });
        List<PCB> completed = new ArrayList<>(sorted.size());
        List<String> ticks = new ArrayList<>();
        int time = 0, nextArrival = 0;
        PCB current = null;

        while (completed.size() < sorted.size()) {
            nextArrival = SchedulerUtils.enqueueArrivals(sorted, nextArrival, time, readyQueue);
            // Non-preemptive: once started, keep running until burst finishes
            if (current == null && !readyQueue.isEmpty()) {
                current = readyQueue.poll();
            }
            current = SchedulerUtils.executeOneTick(current, time, ticks, completed);
            time++;
        }
        return SchedulerUtils.buildResult(getName(), completed, ticks);
    }
}
