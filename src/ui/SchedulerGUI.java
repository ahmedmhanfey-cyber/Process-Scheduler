package ui;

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
import scheduler.Scheduler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Standalone Swing GUI for visualizing schedules, Gantt charts, and algorithm comparisons.
 * Reuses ProcessFileParser and all Scheduler implementations without altering core logic.
 */
public class SchedulerGUI extends JFrame {
    private static final String[] PRESET_FILES = {
        "tests/01_sample.txt",
        "tests/02_same_arrival.txt",
        "tests/03_convoy_effect.txt",
        "tests/04_arrival_gaps.txt",
        "tests/05_starvation.txt"
    };

    private static final Color[] PALETTE = {
        new Color(59, 130, 246),  // blue
        new Color(16, 185, 129),  // emerald
        new Color(245, 158, 11),  // amber
        new Color(139, 92, 246),  // violet
        new Color(236, 72, 153),  // pink
        new Color(20, 184, 166),  // teal
        new Color(249, 115, 22),  // orange
        new Color(99, 102, 241)   // indigo
    };

    private final JComboBox<String> fileBox;
    private final JComboBox<String> algoBox;
    private final JSpinner quantumSpinner;
    private final GanttPanel ganttPanel;
    private final JLabel ganttTextLabel;
    private final JLabel metricsBanner;
    private final DefaultTableModel processTableModel;
    private final DefaultTableModel comparisonTableModel;
    private final JTable comparisonTable;

    private List<SimulationResult> currentResults = new ArrayList<>();
    private boolean updatingSelection = false;

    public SchedulerGUI() {
        super("CPU Process Scheduler Simulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 680));
        setLayout(new BorderLayout(10, 10));

        // Top controls bar
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        controls.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 224, 230)));

        fileBox = new JComboBox<>(PRESET_FILES);
        fileBox.setEditable(true);
        fileBox.setPreferredSize(new Dimension(220, 28));

        JButton browseBtn = new JButton("Browse...");
        browseBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chooseFile();
            }
        });

        quantumSpinner = new JSpinner(new SpinnerNumberModel(4, 1, 100, 1));
        quantumSpinner.setPreferredSize(new Dimension(60, 28));

        algoBox = new JComboBox<>(new String[] {
            "First-Come, First-Served (FCFS)",
            "Shortest Job First (SJF)",
            "Shortest Remaining Time (SRT)",
            "Round Robin (RR)",
            "Priority (Non-Preemptive)",
            "Priority (Preemptive)"
        });
        algoBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!updatingSelection) {
                    displaySelectedAlgorithm(algoBox.getSelectedIndex());
                }
            }
        });

        JButton runBtn = new JButton("Run Simulation");
        runBtn.setFont(runBtn.getFont().deriveFont(Font.BOLD));
        runBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                runSimulation();
            }
        });

        controls.add(new JLabel("Workload:"));
        controls.add(fileBox);
        controls.add(browseBtn);
        controls.add(new JLabel("RR Quantum:"));
        controls.add(quantumSpinner);
        controls.add(new JLabel("View:"));
        controls.add(algoBox);
        controls.add(runBtn);
        add(controls, BorderLayout.NORTH);

        // Center: Gantt chart + metrics banner + split tables
        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        JPanel ganttCard = new JPanel(new BorderLayout(6, 6));
        ganttCard.setBorder(BorderFactory.createTitledBorder("Gantt Chart Timeline (hover segments for details)"));
        ganttPanel = new GanttPanel();
        ganttTextLabel = new JLabel(" ");
        ganttTextLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        ganttTextLabel.setBorder(BorderFactory.createEmptyBorder(0, 6, 4, 6));

        metricsBanner = new JLabel(" ", SwingConstants.LEFT);
        metricsBanner.setFont(metricsBanner.getFont().deriveFont(Font.BOLD, 13f));
        metricsBanner.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));

        ganttCard.add(ganttPanel, BorderLayout.CENTER);
        JPanel ganttFooter = new JPanel(new GridLayout(2, 1, 2, 2));
        ganttFooter.add(ganttTextLabel);
        ganttFooter.add(metricsBanner);
        ganttCard.add(ganttFooter, BorderLayout.SOUTH);

        // Per-process table
        processTableModel = createReadOnlyModel(new String[] {
            "PID", "Arrival", "Burst", "Priority", "Start", "Finish", "Waiting", "Turnaround", "Response"
        });
        JTable processTable = createStyledTable(processTableModel);
        JScrollPane processScroll = new JScrollPane(processTable);
        processScroll.setBorder(BorderFactory.createTitledBorder("Per-Process Metrics (Selected Algorithm)"));

        // Comparison summary table (clicking a row switches the active Gantt view)
        comparisonTableModel = createReadOnlyModel(new String[] {
            "Algorithm", "Avg Wait", "Avg Turnaround", "Avg Response", "CPU Util (%)", "Throughput", "Context Switches"
        });
        comparisonTable = createStyledTable(comparisonTableModel);
        comparisonTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        comparisonTable.getColumnModel().getColumn(0).setPreferredWidth(250);
        comparisonTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting() && !updatingSelection) {
                    int row = comparisonTable.getSelectedRow();
                    if (row >= 0 && row < currentResults.size()) {
                        displaySelectedAlgorithm(row);
                    }
                }
            }
        });
        JScrollPane comparisonScroll = new JScrollPane(comparisonTable);
        comparisonScroll.setBorder(BorderFactory.createTitledBorder("All 6 Algorithms Comparison (click a row to inspect)"));

        JSplitPane tablesSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, processScroll, comparisonScroll);
        tablesSplit.setResizeWeight(0.5);

        centerPanel.add(ganttCard, BorderLayout.NORTH);
        centerPanel.add(tablesSplit, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
        runSimulation();
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser(new File("."));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            fileBox.setSelectedItem(chooser.getSelectedFile().getPath());
            runSimulation();
        }
    }

    private void runSimulation() {
        Object selectedFile = fileBox.getSelectedItem();
        String path = (selectedFile != null) ? selectedFile.toString().trim() : "";
        int quantum = (Integer) quantumSpinner.getValue();

        try {
            List<PCB> processes = ProcessFileParser.parse(path);
            SchedulerConfig config = new SchedulerConfig(quantum);
            Scheduler[] schedulers = {
                new FCFSScheduler(),
                new SJFScheduler(),
                new SRTScheduler(),
                new RoundRobinScheduler(),
                new PriorityNonPreemptiveScheduler(),
                new PriorityPreemptiveScheduler()
            };

            List<SimulationResult> results = new ArrayList<>();
            comparisonTableModel.setRowCount(0);
            for (int i = 0; i < schedulers.length; i++) {
                SimulationResult r = schedulers[i].schedule(processes, config);
                results.add(r);
                comparisonTableModel.addRow(new Object[] {
                    r.getAlgorithmName(),
                    String.format(Locale.US, "%.2f", r.getAverageWaitingTime()),
                    String.format(Locale.US, "%.2f", r.getAverageTurnaroundTime()),
                    String.format(Locale.US, "%.2f", r.getAverageResponseTime()),
                    String.format(Locale.US, "%.2f%%", r.getCpuUtilization()),
                    String.format(Locale.US, "%.3f", r.getThroughput()),
                    r.getTotalContextSwitches()
                });
            }

            currentResults = results;
            int idx = Math.max(0, algoBox.getSelectedIndex());
            displaySelectedAlgorithm(idx);
        } catch (IllegalArgumentException | IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Input Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void displaySelectedAlgorithm(int index) {
        if (index < 0 || index >= currentResults.size()) {
            return;
        }
        updatingSelection = true;
        try {
            algoBox.setSelectedIndex(index);
            comparisonTable.setRowSelectionInterval(index, index);

            SimulationResult r = currentResults.get(index);
            ganttPanel.setResult(r);
            ganttTextLabel.setText("Text Gantt: " + ReportPrinter.formatGanttChart(r.getGanttChart()));
            metricsBanner.setText(String.format(
                    Locale.US,
                    "Avg Wait: %.2f   |   Avg Turnaround: %.2f   |   Avg Response: %.2f   |   CPU Util: %.2f%%   |   Throughput: %.3f   |   Context Switches: %d",
                    r.getAverageWaitingTime(),
                    r.getAverageTurnaroundTime(),
                    r.getAverageResponseTime(),
                    r.getCpuUtilization(),
                    r.getThroughput(),
                    r.getTotalContextSwitches()));

            processTableModel.setRowCount(0);
            for (PCB p : r.getProcesses()) {
                processTableModel.addRow(new Object[] {
                    p.getPid(), p.getArrivalTime(), p.getBurstTime(), p.getPriority(),
                    p.getStartTime(), p.getFinishTime(), p.getWaitingTime(),
                    p.getTurnaroundTime(), p.getResponseTime()
                });
            }
        } finally {
            updatingSelection = false;
        }
    }

    private DefaultTableModel createReadOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c = 1; c < table.getColumnCount(); c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(rightRenderer);
        }
        return table;
    }

    /**
     * Custom painted proportional Gantt bar timeline with hover tooltips.
     */
    private static class GanttPanel extends JPanel {
        private List<GanttSegment> segments = new ArrayList<>();
        private final Map<String, Color> pidColors = new HashMap<>();
        private int totalTime = 0;

        GanttPanel() {
            setPreferredSize(new Dimension(900, 100));
            setBackground(Color.WHITE);
            ToolTipManager.sharedInstance().registerComponent(this);
        }

        void setResult(SimulationResult result) {
            this.segments = result.getGanttChart();
            this.pidColors.clear();
            int colorIdx = 0;
            for (PCB p : result.getProcesses()) {
                pidColors.put(p.getPid(), PALETTE[colorIdx % PALETTE.length]);
                colorIdx++;
            }
            this.totalTime = segments.isEmpty() ? 0 : segments.get(segments.size() - 1).getEndTime();
            repaint();
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            if (totalTime <= 0 || segments.isEmpty()) return null;
            int pad = 20;
            int drawWidth = getWidth() - 2 * pad;
            if (drawWidth <= 0) return null;

            for (GanttSegment seg : segments) {
                int x1 = pad + (int) Math.round((seg.getStartTime() / (double) totalTime) * drawWidth);
                int x2 = pad + (int) Math.round((seg.getEndTime() / (double) totalTime) * drawWidth);
                if (e.getX() >= x1 && e.getX() <= x2 && e.getY() >= 18 && e.getY() <= 64) {
                    int duration = seg.getEndTime() - seg.getStartTime();
                    return seg.getLabel() + ": [" + seg.getStartTime() + " - " + seg.getEndTime() + "] (duration " + duration + ")";
                }
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (totalTime <= 0 || segments.isEmpty()) return;

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int pad = 20;
            int drawWidth = getWidth() - 2 * pad;
            int barTop = 18;
            int barHeight = 46;
            FontMetrics fm = g2.getFontMetrics();
            int lastLabelX = -100;

            for (int i = 0; i < segments.size(); i++) {
                GanttSegment seg = segments.get(i);
                int x1 = pad + (int) Math.round((seg.getStartTime() / (double) totalTime) * drawWidth);
                int x2 = pad + (int) Math.round((seg.getEndTime() / (double) totalTime) * drawWidth);
                int w = Math.max(2, x2 - x1);

                Color fill = seg.isIdle() ? new Color(226, 232, 240) : pidColors.getOrDefault(seg.getLabel(), PALETTE[0]);
                g2.setColor(fill);
                g2.fillRect(x1, barTop, w, barHeight);
                g2.setColor(Color.DARK_GRAY);
                g2.drawRect(x1, barTop, w, barHeight);

                // Draw PID label centered inside the bar if it fits
                String label = seg.getLabel();
                int textWidth = fm.stringWidth(label);
                if (w >= textWidth + 6) {
                    g2.setColor(seg.isIdle() ? Color.DARK_GRAY : Color.WHITE);
                    g2.drawString(label, x1 + (w - textWidth) / 2, barTop + (barHeight + fm.getAscent()) / 2 - 2);
                }

                // Draw tick timestamp along bottom without overlapping neighbors
                if (x1 - lastLabelX >= 22) {
                    g2.setColor(Color.DARK_GRAY);
                    String startStr = String.valueOf(seg.getStartTime());
                    g2.drawString(startStr, x1 - fm.stringWidth(startStr) / 2, barTop + barHeight + 16);
                    lastLabelX = x1;
                }
            }

            // Always draw final end timestamp
            int endX = pad + drawWidth;
            String endStr = String.valueOf(totalTime);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(endStr, endX - fm.stringWidth(endStr) / 2, barTop + barHeight + 16);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new SchedulerGUI().setVisible(true);
            }
        });
    }
}
