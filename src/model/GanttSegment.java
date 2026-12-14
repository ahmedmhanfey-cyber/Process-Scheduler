package model;

public class GanttSegment {
    private final int startTime;
    private final int endTime;
    private final String label;

    public GanttSegment(int startTime, int endTime, String label) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.label = label;
    }

    public int getStartTime() { return startTime; }
    public int getEndTime() { return endTime; }
    public String getLabel() { return label; }
    public boolean isIdle() { return "IDLE".equals(label); }

    @Override
    public String toString() {
        return "[" + startTime + "-" + endTime + " " + label + "]";
    }
}
