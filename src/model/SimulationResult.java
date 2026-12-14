package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SimulationResult {
    private final String algorithmName;
    private final List<PCB> processes;
    private final List<GanttSegment> ganttChart;
    private final double averageWaitingTime;
    private final double averageTurnaroundTime;
    private final double averageResponseTime;
    private final double cpuUtilization;
    private final double throughput;
    private final int totalContextSwitches;

    public SimulationResult(
            String algorithmName, List<PCB> processes, List<GanttSegment> ganttChart,
            double averageWaitingTime, double averageTurnaroundTime, double averageResponseTime,
            double cpuUtilization, double throughput, int totalContextSwitches) {
        this.algorithmName = algorithmName;
        this.processes = Collections.unmodifiableList(new ArrayList<>(processes));
        this.ganttChart = Collections.unmodifiableList(new ArrayList<>(ganttChart));
        this.averageWaitingTime = averageWaitingTime;
        this.averageTurnaroundTime = averageTurnaroundTime;
        this.averageResponseTime = averageResponseTime;
        this.cpuUtilization = cpuUtilization;
        this.throughput = throughput;
        this.totalContextSwitches = totalContextSwitches;
    }

    public String getAlgorithmName() { return algorithmName; }
    public List<PCB> getProcesses() { return processes; }
    public List<GanttSegment> getGanttChart() { return ganttChart; }
    public double getAverageWaitingTime() { return averageWaitingTime; }
    public double getAverageTurnaroundTime() { return averageTurnaroundTime; }
    public double getAverageResponseTime() { return averageResponseTime; }
    public double getCpuUtilization() { return cpuUtilization; }
    public double getThroughput() { return throughput; }
    public int getTotalContextSwitches() { return totalContextSwitches; }
}
