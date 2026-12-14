package scheduler;

import model.GanttSegment;
import model.PCB;
import model.SimulationResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.function.ToIntFunction;

public final class SchedulerUtils {
    private SchedulerUtils() {}

    // Deep-copy PCBs, reset runtime state, record input order, and sort by arrival time
    public static List<PCB> prepareProcesses(List<PCB> processes) {
        if (processes == null || processes.isEmpty()) {
            throw new IllegalArgumentException("Process list must contain at least one process.");
        }
        List<PCB> copies = new ArrayList<>(processes.size());
        for (int i = 0; i < processes.size(); i++) {
            PCB copy = new PCB(processes.get(i));
            copy.resetExecutionState();
            copy.setInputOrder(i);
            copies.add(copy);
        }
        copies.sort(Comparator.comparingInt(PCB::getArrivalTime).thenComparingInt(PCB::getInputOrder));
        return copies;
    }

    // Order ready queue by primary metric, tie-breaking by arrival time then input order
    public static Comparator<PCB> orderBy(ToIntFunction<PCB> metric) {
        return Comparator.comparingInt(metric)
                .thenComparingInt(PCB::getArrivalTime)
                .thenComparingInt(PCB::getInputOrder);
    }

    // Add all processes arriving at the current tick to the ready queue
    public static int enqueueArrivals(List<PCB> sorted, int nextIndex, int time, Queue<PCB> readyQueue) {
        while (nextIndex < sorted.size() && sorted.get(nextIndex).getArrivalTime() == time) {
            readyQueue.offer(sorted.get(nextIndex));
            nextIndex++;
        }
        return nextIndex;
    }

    // Run 1 clock tick: record IDLE or advance the current process (marks finishTime when done)
    public static PCB executeOneTick(PCB current, int time, List<String> ticks, List<PCB> completed) {
        if (current == null) {
            ticks.add("IDLE");
            return null;
        }
        if (current.getStartTime() == -1) {
            current.setStartTime(time);
        }
        ticks.add(current.getPid());
        current.decrementRemainingTime();
        if (current.getRemainingTime() == 0) {
            current.setFinishTime(time + 1);
            completed.add(current);
            return null;
        }
        return current;
    }

    // Build final SimulationResult with per-process metrics, averages, Gantt chart, and context switches
    public static SimulationResult buildResult(String algorithmName, List<PCB> completed, List<String> ticks) {
        List<PCB> ordered = new ArrayList<>(completed);
        ordered.sort(Comparator.comparingInt(PCB::getInputOrder));

        long sumWait = 0, sumTat = 0, sumResp = 0;
        int totalElapsed = 0;
        for (PCB p : ordered) {
            int tat = p.getFinishTime() - p.getArrivalTime();
            int wait = tat - p.getBurstTime();
            int resp = p.getStartTime() - p.getArrivalTime();
            p.setTurnaroundTime(tat);
            p.setWaitingTime(wait);
            p.setResponseTime(resp);
            sumWait += wait;
            sumTat += tat;
            sumResp += resp;
            if (p.getFinishTime() > totalElapsed) totalElapsed = p.getFinishTime();
        }

        int busyTime = 0;
        for (String tick : ticks) {
            if (!"IDLE".equals(tick)) busyTime++;
        }

        int n = ordered.size();
        double util = totalElapsed > 0 ? (busyTime / (double) totalElapsed) * 100.0 : 0.0;
        double throughput = totalElapsed > 0 ? n / (double) totalElapsed : 0.0;
        List<GanttSegment> gantt = mergeGanttTicks(ticks);

        return new SimulationResult(
                algorithmName, ordered, gantt,
                sumWait / (double) n, sumTat / (double) n, sumResp / (double) n,
                util, throughput, countContextSwitches(gantt));
    }

    private static List<GanttSegment> mergeGanttTicks(List<String> ticks) {
        List<GanttSegment> segments = new ArrayList<>();
        if (ticks.isEmpty()) return segments;

        String label = ticks.get(0);
        int start = 0;
        for (int t = 1; t < ticks.size(); t++) {
            if (!ticks.get(t).equals(label)) {
                segments.add(new GanttSegment(start, t, label));
                label = ticks.get(t);
                start = t;
            }
        }
        segments.add(new GanttSegment(start, ticks.size(), label));
        return segments;
    }

    private static int countContextSwitches(List<GanttSegment> segments) {
        int switches = 0;
        String prevPid = null;
        for (GanttSegment seg : segments) {
            if (seg.isIdle()) continue;
            if (prevPid != null && !prevPid.equals(seg.getLabel())) {
                switches++;
            }
            prevPid = seg.getLabel();
        }
        return switches;
    }
}
