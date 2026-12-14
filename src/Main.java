import io.ProcessFileParser;
import io.ReportPrinter;
import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import scheduler.FCFSScheduler;
import scheduler.PriorityNonPreemptiveScheduler;
import scheduler.PriorityPreemptiveScheduler;
import scheduler.RoundRobinScheduler;
import scheduler.SJFScheduler;
import scheduler.SRTScheduler;
import scheduler.Scheduler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        if (args.length > 2) {
            System.out.println("Usage: java -cp out Main [input-file] [quantum]");
            return;
        }

        try {
            String inputFile = (args.length >= 1) ? args[0] : "tests/01_sample.txt";
            int quantum = (args.length == 2)
                    ? Integer.parseInt(args[1])
                    : SchedulerConfig.DEFAULT_TIME_QUANTUM;

            if (args.length == 0) {
                System.out.println("No arguments provided; running default workload (pass <input-file> [quantum] to customize).");
            }

            List<PCB> processes = ProcessFileParser.parse(inputFile);
            SchedulerConfig config = new SchedulerConfig(quantum);

            Scheduler[] schedulers = {
                new FCFSScheduler(),
                new SJFScheduler(),
                new SRTScheduler(),
                new RoundRobinScheduler(),
                new PriorityNonPreemptiveScheduler(),
                new PriorityPreemptiveScheduler()
            };

            System.out.println("Workload file : " + inputFile + " (" + processes.size() + " processes, RR quantum = " + quantum + ")");
            List<SimulationResult> results = new ArrayList<>();
            for (int i = 0; i < schedulers.length; i++) {
                SimulationResult result = schedulers[i].schedule(processes, config);
                results.add(result);
                ReportPrinter.printResult(result);
            }
            ReportPrinter.printComparisonSummary(results);
        } catch (NumberFormatException e) {
            System.err.println("Error: time quantum must be a positive integer.");
            System.exit(1);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }
}
