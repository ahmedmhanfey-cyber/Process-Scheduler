package scheduler;

import model.PCB;
import model.SchedulerConfig;
import model.SimulationResult;
import java.util.List;

public interface
Scheduler {
    SimulationResult schedule(List<PCB> processes, SchedulerConfig config);
    String getName();
}
