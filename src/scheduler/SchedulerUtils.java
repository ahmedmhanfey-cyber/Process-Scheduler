package scheduler;

import model.GanttSegment;
import model.PCB;
import model.SimulationResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;

public final class SchedulerUtils {
    private SchedulerUtils() {}

    // Deep-copy PCBs, reset runtime fields, and record original input order
    public static List<PCB> copyProcesses(List<PCB> processes) {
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
        return copies;
    }

    // Tie-breaker: earlier arrival time first, then original input order
    public static int compareArrivalThenOrder(PCB a, PCB b) {
        if (a.getArrivalTime() != b.getArrivalTime()) {
            return Integer.compare(a.getArrivalTime(), b.getArrivalTime());
        }
        return Integer.compare(a.getInputOrder(), b.getInputOrder());
    }

    public static List<PCB> sortByArrivalThenOrder(List<PCB> processes) {
        List<PCB> sorted = new ArrayList<>(processes);
        sorted.sort(new Comparator<PCB>() {
            @Override
            public int compare(PCB a, PCB b) {
                return compareArrivalThenOrder(a, b);
            }
        });
        return sorted;
    }

    public static int enqueueArrivals(List<PCB> sorted, int nextIndex, int time, Queue<PCB> readyQueue) {
        while (nextIndex < sorted.size() && sorted.get(nextIndex).getArrivalTime() == time) {
            readyQueue.offer(sorted.get(nextIndex));
            nextIndex++;
        }
        return nextIndex;
    }

    // Execute 1 clock tick: record IDLE or run current process and mark finishTime when done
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

    // Merge consecutive ticks with the same label (PID or IDLE) into Gantt segments
    public static List<GanttSegment> mergeGanttTicks(List<String> ticks) {
        List<GanttSegment> segments = new ArrayList<>();
        if (ticks == null || ticks.isEmpty()) return segments;

        String currentLabel = ticks.get(0);
        int start = 0;
        for (int t = 1; t < ticks.size(); t++) {
            if (!ticks.get(t).equals(currentLabel)) {
                segments.add(new GanttSegment(start, t, currentLabel));
                currentLabel = ticks.get(t);
                start = t;
            }
        }
        segments.add(new GanttSegment(start, ticks.size(), currentLabel));
        return segments;
    }

    // Count switches between different processes (ignore initial dispatch and IDLE)
    public static int countContextSwitches(List<GanttSegment> segments) {
        int switches = 0;
        String prevPid = null;
        for (int i = 0; i < segments.size(); i++) {
            GanttSegment seg = segments.get(i);
            if (seg.isIdle()) continue;
            if (prevPid != null && !prevPid.equals(seg.getLabel())) {
                switches++;
            }
            prevPid = seg.getLabel();
        }
        return switches;
    }

    public static SimulationResult buildResult(String algorithmName, List<PCB> completed, List<String> ticks) {
        List<PCB> ordered = new ArrayList<>(completed);
        ordered.sort(new Comparator<PCB>() {
            @Override
            public int compare(PCB a, PCB b) {
                return Integer.compare(a.getInputOrder(), b.getInputOrder());
            }
        });

        long sumWait = 0, sumTat = 0, sumResp = 0;
        int totalElapsed = 0;
        for (int i = 0; i < ordered.size(); i++) {
            PCB p = ordered.get(i);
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
        for (int i = 0; i < ticks.size(); i++) {
            if (!"IDLE".equals(ticks.get(i))) busyTime++;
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
}
