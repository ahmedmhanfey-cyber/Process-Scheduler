package model;

public class PCB {
    private final String pid;
    private final int arrivalTime;
    private final int burstTime;
    private final int priority;
    private int inputOrder;
    private int remainingTime;
    private int startTime;
    private int finishTime;
    private int waitingTime;
    private int turnaroundTime;
    private int responseTime;

    public PCB(String pid, int arrivalTime, int burstTime, int priority) {
        this(pid, arrivalTime, burstTime, priority, 0);
    }

    public PCB(String pid, int arrivalTime, int burstTime, int priority, int inputOrder) {
        this.pid = pid;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;
        this.inputOrder = inputOrder;
        resetExecutionState();
    }

    // Copy constructor so each scheduler run starts with independent PCB objects
    public PCB(PCB other) {
        this.pid = other.pid;
        this.arrivalTime = other.arrivalTime;
        this.burstTime = other.burstTime;
        this.priority = other.priority;
        this.inputOrder = other.inputOrder;
        this.remainingTime = other.remainingTime;
        this.startTime = other.startTime;
        this.finishTime = other.finishTime;
        this.waitingTime = other.waitingTime;
        this.turnaroundTime = other.turnaroundTime;
        this.responseTime = other.responseTime;
    }

    public void resetExecutionState() {
        this.remainingTime = this.burstTime;
        this.startTime = -1;
        this.finishTime = -1;
        this.waitingTime = 0;
        this.turnaroundTime = 0;
        this.responseTime = 0;
    }

    public void decrementRemainingTime() {
        if (remainingTime > 0) remainingTime--;
    }

    public String getPid() { return pid; }
    public int getArrivalTime() { return arrivalTime; }
    public int getBurstTime() { return burstTime; }
    public int getPriority() { return priority; }
    public int getInputOrder() { return inputOrder; }
    public void setInputOrder(int inputOrder) { this.inputOrder = inputOrder; }
    public int getRemainingTime() { return remainingTime; }
    public int getStartTime() { return startTime; }
    public void setStartTime(int startTime) { this.startTime = startTime; }
    public int getFinishTime() { return finishTime; }
    public void setFinishTime(int finishTime) { this.finishTime = finishTime; }
    public int getWaitingTime() { return waitingTime; }
    public void setWaitingTime(int waitingTime) { this.waitingTime = waitingTime; }
    public int getTurnaroundTime() { return turnaroundTime; }
    public void setTurnaroundTime(int turnaroundTime) { this.turnaroundTime = turnaroundTime; }
    public int getResponseTime() { return responseTime; }
    public void setResponseTime(int responseTime) { this.responseTime = responseTime; }
}
