package scheduler;

import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class FCFSScheduler implements Scheduler {
    @Override
    public String getName() { return "First-Come, First-Served (FCFS)"; }

    @Override
    public SimulationResult schedule(List<PCB> processes, SchedulerConfig config) {
        List<PCB> sorted = SchedulerUtils.prepareProcesses(processes);
        Queue<PCB> readyQueue = new ArrayDeque<>(); // FIFO order by arrival
        List<PCB> completed = new ArrayList<>();
        List<String> ticks = new ArrayList<>();
        int time = 0, nextArrival = 0;
        PCB current = null;

        while (completed.size() < sorted.size()) {
            nextArrival = SchedulerUtils.enqueueArrivals(sorted, nextArrival, time, readyQueue);
            // Non-preemptive: pick next process only when CPU is free
            if (current == null && !readyQueue.isEmpty()) {
                current = readyQueue.poll();
            }
            current = SchedulerUtils.executeOneTick(current, time, ticks, completed);
            time++;
        }
        return SchedulerUtils.buildResult(getName(), completed, ticks);
    }
}
