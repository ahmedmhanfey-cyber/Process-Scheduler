package io;

import model.GanttSegment;
import model.PCB;
import model.SimulationResult;
import java.util.List;
import java.util.Locale;

public final class ReportPrinter {
    private ReportPrinter() {}

    public static String formatGanttChart(List<GanttSegment> segments) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.size(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(segments.get(i).toString());
        }
        return sb.toString();
    }

    public static void printResult(SimulationResult result) {
        System.out.println("================================================================================");
        System.out.println("Algorithm: " + result.getAlgorithmName());
        System.out.println("Gantt Chart: " + formatGanttChart(result.getGanttChart()));
        System.out.println();

        List<PCB> processes = result.getProcesses();
        int pidWidth = 4;
        for (int i = 0; i < processes.size(); i++) {
            pidWidth = Math.max(pidWidth, processes.get(i).getPid().length());
        }

        String headerFmt = "%-" + pidWidth + "s | %7s | %5s | %8s | %5s | %6s | %7s | %10s | %8s%n";
        String rowFmt = "%-" + pidWidth + "s | %7d | %5d | %8d | %5d | %6d | %7d | %10d | %8d%n";
        System.out.printf(Locale.US, headerFmt,
                "PID", "Arrival", "Burst", "Priority", "Start", "Finish", "Waiting", "Turnaround", "Response");
        System.out.println("-".repeat(pidWidth + 78));

        for (int i = 0; i < processes.size(); i++) {
            PCB p = processes.get(i);
            System.out.printf(Locale.US, rowFmt,
                    p.getPid(), p.getArrivalTime(), p.getBurstTime(), p.getPriority(),
                    p.getStartTime(), p.getFinishTime(), p.getWaitingTime(), p.getTurnaroundTime(), p.getResponseTime());
        }

        System.out.println();
        System.out.printf(Locale.US, "Average Waiting Time    : %.2f%n", result.getAverageWaitingTime());
        System.out.printf(Locale.US, "Average Turnaround Time : %.2f%n", result.getAverageTurnaroundTime());
        System.out.printf(Locale.US, "Average Response Time   : %.2f%n", result.getAverageResponseTime());
        System.out.printf(Locale.US, "CPU Utilization         : %.2f%%%n", result.getCpuUtilization());
        System.out.printf(Locale.US, "Throughput              : %.3f processes/unit time%n", result.getThroughput());
        System.out.printf(Locale.US, "Total Context Switches  : %d%n%n", result.getTotalContextSwitches());
    }

    public static void printComparisonSummary(List<SimulationResult> results) {
        if (results.size() <= 1) return;
        System.out.println("====================================================================================================");
        System.out.println("SUMMARY COMPARISON");
        System.out.println("----------------------------------------------------------------------------------------------------");
        System.out.printf(Locale.US, "%-42s | %8s | %8s | %8s | %7s | %10s | %4s%n",
                "Algorithm", "Avg Wait", "Avg TAT", "Avg Resp", "CPU %", "Throughput", "CS");
        System.out.println("----------------------------------------------------------------------------------------------------");
        for (int i = 0; i < results.size(); i++) {
            SimulationResult r = results.get(i);
            System.out.printf(Locale.US, "%-42s | %8.2f | %8.2f | %8.2f | %6.2f%% | %10.3f | %4d%n",
                    r.getAlgorithmName(), r.getAverageWaitingTime(), r.getAverageTurnaroundTime(),
                    r.getAverageResponseTime(), r.getCpuUtilization(), r.getThroughput(), r.getTotalContextSwitches());
        }
        System.out.println("====================================================================================================");
    }
}
