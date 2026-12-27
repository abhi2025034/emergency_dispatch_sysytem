import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.SwingUtilities;
import java.util.function.Supplier;


public class MainFrame extends JFrame {

    private final GuiController controller = new GuiController();

    // output and status
    private final JTextArea output = new JTextArea(28, 60);
    private final JLabel messageLabel = new JLabel(" ");
    private final StatusPanel statusPanel = new StatusPanel(controller.getManager());

    // unit form
    private final JTextField unitIdField = new JTextField(12);
    private final JTextField unitNameField = new JTextField(12);
    private final JTextField unitSpeedField = new JTextField(12);
    private final JTextField unitTrafficField = new JTextField("1.0", 12);
    private final JComboBox<String> unitTypeBox =
            new JComboBox<>(GuiController.UNIT_TYPES);

    // incident form
    private final JTextField incIdField = new JTextField(12);
    private final JTextField incDescField = new JTextField(12);
    private final JTextField incDistField = new JTextField(12);
    private final JComboBox<String> incTypeBox =
            new JComboBox<>(GuiController.INCIDENT_TYPES);
    private final JSlider severitySlider = new JSlider(1, 5, 3);
    private final JLabel severityLabel = new JLabel("Severity: 3");
    private final JPanel incidentCards = new JPanel(new CardLayout());

    // subtype-specific incident fields
    private final JTextField medPatients = new JTextField(8);
    private final JTextField medCritical = new JTextField(8);
    private final JTextField fireArea = new JTextField(8);
    private final JCheckBox fireHazmat = new JCheckBox("Hazardous material present");
    private final JTextField repUsers = new JTextField(8);
    private final JCheckBox repCritical = new JCheckBox("Critical service affected");
    private final JTextField searchMissing = new JTextField(8);
    private final JTextField searchArea = new JTextField(8);
    private final JTextField powUsers = new JTextField(8);
    private final JTextField powOutage = new JTextField(8);
    private final JCheckBox powFacilities = new JCheckBox("Critical facilities affected");

    // view / dispatch controls
    private final JRadioButton openRadio = new JRadioButton("OPEN", true);
    private final JRadioButton assignedRadio = new JRadioButton("ASSIGNED");
    private final JRadioButton resolvedRadio = new JRadioButton("RESOLVED");
    private String selectedStatus = "OPEN";
    private final JTextField dispatchIdField = new JTextField(8);
    private final JLabel activeLabel = new JLabel("Active responses: 0");

    public MainFrame() {
        super("Emergency Response Control Centre");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        setJMenuBar(buildMenuBar());

        add(buildOutputArea(), BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(8, 8));
        right.add(buildFormTabs(), BorderLayout.WEST);
        right.add(buildControlPanel(), BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(buildMessageBar(), BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);

        show("Welcome. Add units and incidents, or use File > Load.");
        updateTrafficFieldState();
    }


    private JMenuBar buildMenuBar() {
        JMenu file = new JMenu("File");
        JMenuItem load = new JMenuItem("Load");
        JMenuItem save = new JMenuItem("Save");
        JMenuItem exit = new JMenuItem("Exit");

        load.addActionListener(e -> onLoad());
        save.addActionListener(e -> onSave());
        exit.addActionListener(e -> onExit());

        file.add(load);
        file.add(save);
        file.addSeparator();
        file.add(exit);

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        return bar;
    }

    private JTabbedPane buildFormTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Add Unit", buildUnitForm());
        tabs.addTab("Report Incident", buildIncidentForm());
        return tabs;
    }

    private JPanel buildUnitForm() {
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Unit type:"));
        form.add(unitTypeBox);
        form.add(new JLabel("Unit ID:"));
        form.add(unitIdField);
        form.add(new JLabel("Name:"));
        form.add(unitNameField);
        form.add(new JLabel("Max speed (km/h):"));
        form.add(unitSpeedField);
        form.add(new JLabel("Traffic factor (>= 1.0):"));
        form.add(unitTrafficField);

        JButton add = new JButton("Add Unit");
        add.addActionListener(e -> onAddUnit());
        unitTypeBox.addActionListener(e -> updateTrafficFieldState());

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonRow.add(add);

        JPanel wrapper = new JPanel(new BorderLayout(6, 6));
        wrapper.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        wrapper.add(form, BorderLayout.NORTH);
        wrapper.add(buttonRow, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildIncidentForm() {
        JPanel common = new JPanel(new GridLayout(0, 2, 6, 6));
        common.add(new JLabel("Incident type:"));
        common.add(incTypeBox);
        common.add(new JLabel("Incident ID:"));
        common.add(incIdField);
        common.add(new JLabel("Description:"));
        common.add(incDescField);
        common.add(new JLabel("Distance from base (km):"));
        common.add(incDistField);

        severitySlider.setMajorTickSpacing(1);
        severitySlider.setPaintTicks(true);
        severitySlider.setPaintLabels(true);
        severitySlider.setSnapToTicks(true);
        severitySlider.addChangeListener(e ->
                severityLabel.setText("Severity: " + severitySlider.getValue()));

        JPanel sliderPanel = new JPanel(new BorderLayout());
        sliderPanel.add(severityLabel, BorderLayout.NORTH);
        sliderPanel.add(severitySlider, BorderLayout.CENTER);

        // one card of type-specific fields per incident type
        incidentCards.add(twoFieldCard("Patient count:", medPatients,
                "Critical patients:", medCritical), "MEDICAL");
        incidentCards.add(fieldAndCheckCard("Affected area:", fireArea, fireHazmat), "FIRE");
        incidentCards.add(fieldAndCheckCard("Affected users:", repUsers, repCritical), "REPAIR");
        incidentCards.add(twoFieldCard("Missing persons:", searchMissing,
                "Search area:", searchArea), "SEARCH");

        JPanel power = new JPanel(new GridLayout(0, 2, 6, 6));
        power.add(new JLabel("Affected users:"));
        power.add(powUsers);
        power.add(new JLabel("Outage (minutes):"));
        power.add(powOutage);
        power.add(powFacilities);
        incidentCards.add(power, "POWER");

        incTypeBox.addActionListener(e -> onIncidentTypeChanged());

        JButton report = new JButton("Report Incident");
        report.addActionListener(e -> onAddIncident());
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonRow.add(report);

        JPanel top = new JPanel(new BorderLayout(6, 6));
        top.add(common, BorderLayout.NORTH);
        top.add(sliderPanel, BorderLayout.CENTER);

        JPanel middle = new JPanel(new BorderLayout(6, 6));
        middle.add(top, BorderLayout.NORTH);
        middle.add(incidentCards, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new BorderLayout(6, 6));
        wrapper.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        wrapper.add(middle, BorderLayout.NORTH);
        wrapper.add(buttonRow, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel twoFieldCard(String l1, JTextField f1, String l2, JTextField f2) {
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel(l1));
        p.add(f1);
        p.add(new JLabel(l2));
        p.add(f2);
        return p;
    }

    private JPanel fieldAndCheckCard(String label, JTextField field, JCheckBox box) {
        JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
        p.add(new JLabel(label));
        p.add(field);
        p.add(box);
        return p;
    }

    private JScrollPane buildOutputArea() {
        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createTitledBorder("Output"));
        return scroll;
    }

    private JPanel buildControlPanel() {

        JButton allUnits = new JButton("Show All Units");
        JButton allIncidents = new JButton("Show All Incidents");
        JButton availUnits = new JButton("Show Available Units");
        JButton byStatus = new JButton("Show Incidents by Status");

        allUnits.addActionListener(e -> onShowAllUnits());
        allIncidents.addActionListener(e -> onShowAllIncidents());
        availUnits.addActionListener(e -> onShowAvailableUnits());
        byStatus.addActionListener(e -> onShowByStatus());

        ButtonGroup group = new ButtonGroup();
        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        for (JRadioButton r : new JRadioButton[]{openRadio, assignedRadio, resolvedRadio}) {
            group.add(r);
            radios.add(r);
            r.addActionListener(e -> onStatusSelected(r.getText()));
        }

        JPanel viewBox = new JPanel(new GridLayout(0, 1, 4, 4));
        viewBox.setBorder(BorderFactory.createTitledBorder("View"));
        viewBox.add(allUnits);
        viewBox.add(allIncidents);
        viewBox.add(availUnits);
        viewBox.add(radios);
        viewBox.add(byStatus);


        JButton preview = new JButton("Preview");
        JButton dispatch = new JButton("Dispatch");
        JButton resolve = new JButton("Resolve");
        JButton startResponse = new JButton("Start Response");
        startResponse.addActionListener(e -> onStartResponse());
        preview.addActionListener(e -> onPreview());
        dispatch.addActionListener(e -> onDispatch());
        resolve.addActionListener(e -> onResolve());

        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        idRow.add(new JLabel("Incident ID:"));
        idRow.add(dispatchIdField);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 4, 4));
        buttons.add(preview);
        buttons.add(dispatch);
        buttons.add(startResponse);
        buttons.add(resolve);

        JPanel dispatchBox = new JPanel(new BorderLayout(4, 4));
        dispatchBox.setBorder(BorderFactory.createTitledBorder("Dispatch"));
        dispatchBox.add(idRow, BorderLayout.NORTH);
        dispatchBox.add(buttons, BorderLayout.CENTER);
        dispatchBox.add(activeLabel, BorderLayout.SOUTH);

        // --- report ---
        JButton report = new JButton("System Report");
        report.addActionListener(e -> onReport());

        JPanel lower = new JPanel(new BorderLayout(6, 6));
        lower.add(dispatchBox, BorderLayout.NORTH);
        lower.add(report, BorderLayout.CENTER);

        JPanel stack = new JPanel(new BorderLayout(6, 6));
        stack.add(viewBox, BorderLayout.NORTH);
        stack.add(lower, BorderLayout.CENTER);

        JPanel chart = new JPanel(new BorderLayout());
        chart.setBorder(BorderFactory.createTitledBorder("Status"));
        chart.add(statusPanel, BorderLayout.CENTER);

        JPanel east = new JPanel(new BorderLayout(6, 6));
        east.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        east.add(stack, BorderLayout.NORTH);
        east.add(chart, BorderLayout.CENTER);
        return east;
    }

    private JPanel buildMessageBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(2, 8, 4, 8));
        bar.add(messageLabel, BorderLayout.CENTER);
        return bar;
    }

    // ==================================================================
    // Event handlers: short, one job each
    // ==================================================================

    private void onAddUnit() {
        perform(() -> controller.addUnit(
                (String) unitTypeBox.getSelectedItem(),
                unitIdField.getText(),
                unitNameField.getText(),
                unitSpeedField.getText(),
                unitTrafficField.getText()), true);
        clearUnitFormOnSuccess();
    }

    private void onAddIncident() {
        String type = (String) incTypeBox.getSelectedItem();
        String a;
        String b = "";
        boolean flag = false;

        switch (type) {
            case "MEDICAL" -> { a = medPatients.getText(); b = medCritical.getText(); }
            case "FIRE" -> { a = fireArea.getText(); flag = fireHazmat.isSelected(); }
            case "REPAIR" -> { a = repUsers.getText(); flag = repCritical.isSelected(); }
            case "SEARCH" -> { a = searchMissing.getText(); b = searchArea.getText(); }
            default -> { a = powUsers.getText(); b = powOutage.getText();
                         flag = powFacilities.isSelected(); }
        }

        final String fa = a, fb = b;
        final boolean ff = flag;
        perform(() -> controller.addIncident(type,
                incIdField.getText(), incDescField.getText(),
                incDistField.getText(), severitySlider.getValue(),
                fa, fb, ff), true);
    }

    private void onIncidentTypeChanged() {
        ((CardLayout) incidentCards.getLayout())
                .show(incidentCards, (String) incTypeBox.getSelectedItem());
    }

    /** Ground units have a traffic factor; drones and power units do not. */
    private void updateTrafficFieldState() {
        String type = (String) unitTypeBox.getSelectedItem();
        boolean ground = !"SEARCH_DRONE".equals(type) && !"POWER_UNIT".equals(type);
        unitTrafficField.setEnabled(ground);
    }

    private void onStatusSelected(String status) {
        selectedStatus = status;
        setMessage("Status filter set to " + status + ".", false);
    }

    private void onShowAllUnits() { perform(controller::showAllUnits, false); }

    private void onShowAllIncidents() { perform(controller::showAllIncidents, false); }

    private void onShowAvailableUnits() { perform(controller::showAvailableUnits, false); }

    private void onShowByStatus() {
        perform(() -> controller.showIncidentsByStatus(selectedStatus), false);
    }

    private void onPreview() {
        perform(() -> controller.previewDispatch(dispatchIdField.getText()), false);
    }

    private void onDispatch() {
        perform(() -> controller.dispatch(dispatchIdField.getText()), true);
    }

    private void onResolve() {
        perform(() -> controller.resolve(dispatchIdField.getText()), true);
    }


    private void onStartResponse() {
        try {
            controller.startResponse(dispatchIdField.getText(), responseListener);
            // the "started" / "being handled" lines arrive from the thread itself
        } catch (RuntimeException ex) {
            showError(ex);
        }
        updateActiveLabel();
        statusPanel.repaint();
    }

    private final ResponseListener responseListener = new ResponseListener() {

        @Override
        public void started(String id, int delayMillis) {
            SwingUtilities.invokeLater(() -> log("Response simulation for " + id
                    + " started (" + delayMillis / 1000.0 + " s)."));
        }

        @Override
        public void handling(String id) {
            SwingUtilities.invokeLater(() ->
                    log("Incident " + id + " is being handled..."));
        }

        @Override
        public void resolved(String id, String printed) {
            SwingUtilities.invokeLater(() -> {
                log(printed + "Incident " + id + " resolved.");
                log(controller.showEverything());
                setMessage("Incident " + id + " resolved.", false);
                statusPanel.repaint();
            });
        }

        @Override
        public void interrupted(String id) {
            SwingUtilities.invokeLater(() -> {
                log("Response simulation for " + id
                        + " was interrupted; incident left ASSIGNED.");
                setMessage("Response for " + id + " interrupted.", true);
            });
        }

        @Override
        public void failed(String id, String reason) {
            SwingUtilities.invokeLater(() -> {
                log("Response simulation for " + id + " failed: " + reason);
                setMessage("Response for " + id + " failed: " + reason, true);
            });
        }

        @Override
        public void finished(String id) {
            SwingUtilities.invokeLater(() -> {
                updateActiveLabel();
                statusPanel.repaint();
            });
        }
    };


    private void log(String text) {
        output.append("\n" + text.trim() + "\n");
        output.setCaretPosition(output.getDocument().getLength());
    }

    private void updateActiveLabel() {
        activeLabel.setText("Active responses: " + controller.activeCount());
    }

    private void onReport() {
        perform(controller::report, false);
    }

    private void onSave() {
        String prefix = askPrefix("Save to files with prefix:");
        if (prefix != null) {
            perform(() -> controller.save(prefix), false);
        }
    }

    private void onLoad() {
        String prefix = askPrefix("Load from files with prefix:");
        if (prefix != null) {
            perform(() -> controller.load(prefix), true);
        }
    }

    private void onExit() {
        controller.interruptAll();      // sleeping response threads get an InterruptedException
        dispose();
        System.exit(0);
    }


    private void perform(Supplier<String> action, boolean showStateAfter) {
        try {
            String result = action.get();
            if (showStateAfter) {
                show(result + "\n\n" + controller.showEverything());
            } else {
                show(result);
            }
            setMessage(firstLine(result), false);
            lastActionFailed = false;
        } catch (RuntimeException ex) {
            showError(ex);
            lastActionFailed = true;
        }
        statusPanel.repaint();
    }

    private void showError(RuntimeException ex) {
        String msg = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        output.append("\nERROR: " + msg + "\n");
        output.setCaretPosition(output.getDocument().getLength());
        setMessage("Error: " + msg, true);
    }

    private boolean lastActionFailed = false;

    private void clearUnitFormOnSuccess() {
        if (!lastActionFailed) {
            unitIdField.setText("");
            unitNameField.setText("");
            unitSpeedField.setText("");
        }
    }

    private void show(String text) {
        output.setText(text);
        output.setCaretPosition(0);
    }

    private void setMessage(String text, boolean error) {
        messageLabel.setForeground(error ? new Color(176, 0, 32) : Color.DARK_GRAY);
        messageLabel.setText(text);
    }

    private String firstLine(String text) {
        String[] lines = text.trim().split("\\R");
        return lines.length == 0 ? " " : lines[lines.length - 1];
    }

    private String askPrefix(String prompt) {
        String answer = (String) JOptionPane.showInputDialog(this, prompt,
                "File prefix", JOptionPane.PLAIN_MESSAGE, null, null, "emergency");
        return answer == null ? null : answer.trim();
    }
}
