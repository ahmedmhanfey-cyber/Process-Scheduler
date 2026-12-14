import io.ProcessFileParser;
import io.ReportPrinter;
import model.GanttSegment;
import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import scheduler.FCFSScheduler;
import scheduler.PriorityNonPreemptiveScheduler;
import scheduler.PriorityPreemptiveScheduler;
import scheduler.RoundRobinScheduler;
import scheduler.SJFScheduler;
import scheduler.SRTScheduler;
import java.io.IOException;
import java.util.List;

public class VerificationTest {
    private static int checks = 0;

    public static void main(String[] args) throws IOException {
        SchedulerConfig config = new SchedulerConfig(4);

        // 1. Sample workload: verify all 6 algorithms against exact expected metrics and Gantt charts
        List<PCB> sample = ProcessFileParser.parse("tests/01_sample.txt");
        assertSample("FCFS", new FCFSScheduler().schedule(sample, config),
                8.75, 15.25, 8.75, 3, "[0-8 P1] [8-12 P2] [12-21 P3] [21-26 P4]");
        assertSample("SJF", new SJFScheduler().schedule(sample, config),
                7.75, 14.25, 7.75, 3, "[0-8 P1] [8-12 P2] [12-17 P4] [17-26 P3]");
        assertSample("SRT", new SRTScheduler().schedule(sample, config),
                6.50, 13.00, 4.25, 4, "[0-1 P1] [1-5 P2] [5-10 P4] [10-17 P1] [17-26 P3]");
        assertSample("RR (q=4)", new RoundRobinScheduler().schedule(sample, config),
                11.75, 18.25, 4.50, 7, "[0-4 P1] [4-8 P2] [8-12 P3] [12-16 P4] [16-20 P1] [20-24 P3] [24-25 P4] [25-26 P3]");
        assertSample("Priority NP", new PriorityNonPreemptiveScheduler().schedule(sample, config),
                10.00, 16.50, 10.00, 3, "[0-8 P1] [8-17 P3] [17-21 P2] [21-26 P4]");
        assertSample("Priority P", new PriorityPreemptiveScheduler().schedule(sample, config),
                10.75, 17.25, 8.50, 4, "[0-2 P1] [2-11 P3] [11-17 P1] [17-21 P2] [21-26 P4]");

        // 2. Scenario 2 (all arrive at 0): SJF matches SRT and beats FCFS on average waiting time
        List<PCB> sameArrival = ProcessFileParser.parse("tests/02_same_arrival.txt");
        SimulationResult fcfsSame = new FCFSScheduler().schedule(sameArrival, config);
        SimulationResult sjfSame = new SJFScheduler().schedule(sameArrival, config);
        SimulationResult srtSame = new SRTScheduler().schedule(sameArrival, config);
        assertTrue("Scenario 2: SJF matches SRT and beats FCFS",
                Math.abs(sjfSame.getAverageWaitingTime() - srtSame.getAverageWaitingTime()) < 1e-6
                        && sjfSame.getAverageWaitingTime() < fcfsSame.getAverageWaitingTime());

        // 3. Scenario 3 (convoy effect): SRT and Round Robin significantly reduce FCFS convoy waiting
        List<PCB> convoy = ProcessFileParser.parse("tests/03_convoy_effect.txt");
        SimulationResult fcfsConvoy = new FCFSScheduler().schedule(convoy, config);
        SimulationResult srtConvoy = new SRTScheduler().schedule(convoy, config);
        SimulationResult rrConvoy = new RoundRobinScheduler().schedule(convoy, config);
        assertTrue("Scenario 3: SRT and RR avoid FCFS convoy delay",
                srtConvoy.getAverageWaitingTime() < fcfsConvoy.getAverageWaitingTime()
                        && rrConvoy.getAverageWaitingTime() < fcfsConvoy.getAverageWaitingTime());

        // 4. Scenario 4 (arrival gaps): IDLE segments appear and CPU utilization is below 100%
        List<PCB> gaps = ProcessFileParser.parse("tests/04_arrival_gaps.txt");
        SimulationResult fcfsGaps = new FCFSScheduler().schedule(gaps, config);
        boolean hasIdle = false;
        for (GanttSegment seg : fcfsGaps.getGanttChart()) {
            if (seg.isIdle()) hasIdle = true;
        }
        assertTrue("Scenario 4: IDLE interval recorded and utilization < 100%",
                hasIdle && Math.abs(fcfsGaps.getCpuUtilization() - 56.0) < 1e-6);

        // 5. Scenario 5 (starvation): P_LOW waits far longer under Priority than under FCFS/RR
        List<PCB> starvation = ProcessFileParser.parse("tests/05_starvation.txt");
        int waitFcfs = findWaitingTime(new FCFSScheduler().schedule(starvation, config), "P_LOW");
        int waitRr = findWaitingTime(new RoundRobinScheduler().schedule(starvation, config), "P_LOW");
        int waitPrioP = findWaitingTime(new PriorityPreemptiveScheduler().schedule(starvation, config), "P_LOW");
        assertTrue("Scenario 5: P_LOW starved under Priority vs FCFS/RR",
                waitPrioP > waitFcfs && waitPrioP > waitRr);

        System.out.println("Verification passed (" + checks + " checks, 0 failures).");
    }

    private static void assertSample(
            String name, SimulationResult r,
            double wait, double tat, double resp, int cs, String gantt) {
        assertClose(name + " avgWait", wait, r.getAverageWaitingTime());
        assertClose(name + " avgTat", tat, r.getAverageTurnaroundTime());
        assertClose(name + " avgResp", resp, r.getAverageResponseTime());
        assertClose(name + " cpuUtil", 100.0, r.getCpuUtilization());
        assertClose(name + " throughput", 4.0 / 26.0, r.getThroughput());
        assertTrue(name + " contextSwitches", r.getTotalContextSwitches() == cs);
        assertTrue(name + " gantt", gantt.equals(ReportPrinter.formatGanttChart(r.getGanttChart())));
    }

    private static int findWaitingTime(SimulationResult r, String pid) {
        for (PCB p : r.getProcesses()) {
            if (p.getPid().equals(pid)) return p.getWaitingTime();
        }
        throw new AssertionError("Missing PID: " + pid);
    }

    private static void assertClose(String label, double expected, double actual) {
        if (Math.abs(expected - actual) > 1e-6) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
        checks++;
    }

    private static void assertTrue(String label, boolean condition) {
        if (!condition) {
            throw new AssertionError("Failed check: " + label);
        }
        checks++;
    }
}
