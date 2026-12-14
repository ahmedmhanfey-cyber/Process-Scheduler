package model;

public class SchedulerConfig {
    public static final int DEFAULT_TIME_QUANTUM = 4;
    private final int timeQuantum;

    public SchedulerConfig() {
        this(DEFAULT_TIME_QUANTUM);
    }

    public SchedulerConfig(int timeQuantum) {
        if (timeQuantum <= 0) {
            throw new IllegalArgumentException("Time quantum must be positive, got: " + timeQuantum);
        }
        this.timeQuantum = timeQuantum;
    }

    public int getTimeQuantum() { return timeQuantum; }
}
