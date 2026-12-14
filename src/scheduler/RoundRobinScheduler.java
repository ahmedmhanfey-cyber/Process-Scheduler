package scheduler;

import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class RoundRobinScheduler implements Scheduler {
    @Override
    public String getName() { return "Round Robin (RR)"; }

    @Override
    public SimulationResult schedule(List<PCB> processes, SchedulerConfig config) {
        int quantum = (config != null) ? config.getTimeQuantum() : SchedulerConfig.DEFAULT_TIME_QUANTUM;
        List<PCB> sorted = SchedulerUtils.sortByArrivalThenOrder(SchedulerUtils.copyProcesses(processes));
        Queue<PCB> readyQueue = new ArrayDeque<>(); // FIFO ready queue
        List<PCB> completed = new ArrayList<>(sorted.size());
        List<String> ticks = new ArrayList<>();
        int time = 0, nextArrival = 0, quantumUsed = 0;
        PCB current = null;

        while (completed.size() < sorted.size()) {
            // 1. Enqueue arrivals at time t BEFORE quantum-expired re-enqueueing
            nextArrival = SchedulerUtils.enqueueArrivals(sorted, nextArrival, time, readyQueue);
            // 2. If quantum expired with burst left, re-enqueue at back (finished jobs were cleared at tick end)
            if (current != null && quantumUsed == quantum) {
                readyQueue.offer(current);
                current = null;
                quantumUsed = 0;
            }
            // 3. Dispatch next process if CPU is free
            if (current == null && !readyQueue.isEmpty()) {
                current = readyQueue.poll();
                quantumUsed = 0;
            }
            current = SchedulerUtils.executeOneTick(current, time, ticks, completed);
            quantumUsed = (current != null) ? quantumUsed + 1 : 0;
            time++;
        }
        return SchedulerUtils.buildResult(getName() + " (q = " + quantum + ")", completed, ticks);
    }
}
