import Dispatch.DispatchManager;
import Incidents.FireIncident;
import Incidents.Incident;
import Incidents.InfrastructureIncident;
import Incidents.MedicalIncident;
import Incidents.PowerFailureIncident;
import Incidents.SearchIncident;
import Units.Ambulance;
import Units.FireEngine;
import Units.PowerRestorationUnit;
import Units.RepairVan;
import Units.ResponseUnit;
import Units.SearchDrone;

import java.util.HashMap;
import java.util.Map;


public class GuiController {

    public static final String[] UNIT_TYPES =
            {"AMBULANCE", "FIRE_ENGINE", "REPAIR_VAN", "SEARCH_DRONE", "POWER_UNIT"};

    public static final String[] INCIDENT_TYPES =
            {"MEDICAL", "FIRE", "REPAIR", "SEARCH", "POWER"};

    private final DispatchManager manager = new DispatchManager();


    public DispatchManager getManager() {
        return manager;
    }


    public String addUnit(String type, String id, String name,
                          String speedText, String trafficText) {

        id = requireText("Unit ID", id);
        name = requireText("Name", name);
        double speed = parseDouble("Max speed", speedText, 0, false);

        ResponseUnit unit;

        switch (type) {
            case "AMBULANCE" -> unit = new Ambulance(id, name, speed,
                    parseDouble("Traffic factor", trafficText, 1.0, true));
            case "FIRE_ENGINE" -> unit = new FireEngine(id, name, speed,
                    parseDouble("Traffic factor", trafficText, 1.0, true));
            case "REPAIR_VAN" -> unit = new RepairVan(id, name, speed,
                    parseDouble("Traffic factor", trafficText, 1.0, true));
            case "SEARCH_DRONE" -> unit = new SearchDrone(id, name, speed);
            case "POWER_UNIT" -> unit = new PowerRestorationUnit(id, name, speed);
            default -> throw new IllegalArgumentException("Unsupported unit type: " + type);
        }

        manager.addUnit(unit);
        return "Response unit " + id + " (" + type + ") added.";
    }


    public String addIncident(String type, String id, String description,
                              String distanceText, int severity,
                              String a, String b, boolean flag) {

        id = requireText("Incident ID", id);
        description = requireText("Description", description);
        double distance = parseDouble("Distance from base", distanceText, 0, true);

        if (severity < 1 || severity > 5) {
            throw new IllegalArgumentException("Severity must be between 1 and 5.");
        }

        Incident incident;

        switch (type) {
            case "MEDICAL" -> {
                int patients = parseInt("Patient count", a, 0, Integer.MAX_VALUE);
                int critical = parseInt("Critical patients", b, 0, patients);
                incident = new MedicalIncident(id, description, distance,
                        severity, patients, critical);
            }
            case "FIRE" -> incident = new FireIncident(id, description, distance,
                    severity, parseDouble("Affected area", a, 0, true), flag);
            case "REPAIR" -> incident = new InfrastructureIncident(id, description,
                    distance, severity,
                    parseInt("Affected users", a, 0, Integer.MAX_VALUE), flag);
            case "SEARCH" -> incident = new SearchIncident(id, description, distance,
                    severity,
                    parseInt("Missing persons", a, 0, Integer.MAX_VALUE),
                    parseDouble("Search area", b, 0, true));
            case "POWER" -> incident = new PowerFailureIncident(id, description,
                    distance, severity,
                    parseInt("Affected users", a, 0, Integer.MAX_VALUE),
                    flag,
                    parseDouble("Outage duration", b, 0, true));
            default -> throw new IllegalArgumentException("Unsupported incident type: " + type);
        }

        manager.addIncident(incident);
        return "Incident " + id + " (" + type + ", severity " + severity + ") reported.";
    }

    // ------------------------------------------------------------------
    // Viewing (existing Assignment 2 display methods)
    // ------------------------------------------------------------------

    public String showAllUnits() {
        return "=== ALL RESPONSE UNITS ===\n" + capture(manager::displayAllUnits);
    }

    public String showAvailableUnits() {
        return "=== AVAILABLE RESPONSE UNITS ===\n" + capture(manager::displayAvailableUnits);
    }

    public String showAllIncidents() {
        return "=== ALL INCIDENTS ===\n" + capture(manager::displayAllIncidents);
    }

    public String showIncidentsByStatus(String status) {
        return "=== INCIDENTS WITH STATUS " + status + " ===\n"
                + capture(() -> manager.displayIncidentsByStatus(status));
    }


    public String showEverything() {
        return showAllUnits() + "\n" + showAllIncidents();
    }


    public String previewDispatch(String incidentId) {
        String id = requireText("Incident ID", incidentId);
        return "=== DISPATCH PREVIEW ===\n"
                + capture(() -> manager.displayDispatchCandidates(id));
    }

    public String dispatch(String incidentId) {
        String id = requireText("Incident ID", incidentId);
        ResponseUnit[] chosen = new ResponseUnit[1];
        String printed = capture(() -> chosen[0] = manager.dispatchBestUnit(id));
        return printed + "Dispatched unit " + chosen[0].getId()
                + " to incident " + id + ".";
    }

    public String resolve(String incidentId) {
        String id = requireText("Incident ID", incidentId);
        if (isSimulationActive(id)) {
            throw new IllegalStateException("Incident " + id
                    + " has a response simulation running; it will resolve itself.");
        }
        String printed = capture(() -> manager.resolveIncident(id));
        return printed + "Incident " + id + " resolved.";
    }

    public String report() {
        return "=== SYSTEM REPORT ===\n" + manager.generateReport();
    }



    private final Map<String, Thread> activeThreads = new HashMap<>();


    public static int delayFor(Incident incident) {
        return 2000 + 1000 * incident.getSeverity();
    }


    public String startResponse(String incidentId, ResponseListener listener) {
        String id = requireText("Incident ID", incidentId);

        Incident incident = manager.findIncident(id);
        if (incident == null) {
            throw new IllegalArgumentException("No incident found with ID " + id + ".");
        }
        if (!incident.isAssigned()) {
            throw new IllegalStateException("Incident " + id + " is " + incident.getStatus()
                    + ". Only an ASSIGNED (already dispatched) incident can be simulated.");
        }

        // check-and-register must be one step, or two quick clicks could
        // both pass the check
        synchronized (activeThreads) {
            if (activeThreads.containsKey(id)) {
                throw new IllegalStateException(
                        "A response simulation for " + id + " is already running.");
            }
            Runnable task = new IncidentResponseTask(manager, id, delayFor(incident),
                    new ResponseListener() {
                        public void started(String i, int d) { listener.started(i, d); }
                        public void handling(String i) { listener.handling(i); }
                        public void resolved(String i, String p) { listener.resolved(i, p); }
                        public void interrupted(String i) { listener.interrupted(i); }
                        public void failed(String i, String r) { listener.failed(i, r); }
                        public void finished(String i) {
                            synchronized (activeThreads) {
                                activeThreads.remove(i);   // allow a later restart
                            }
                            listener.finished(i);
                        }
                    });
            Thread thread = new Thread(task, "Response-" + id);
            thread.setDaemon(true);
            activeThreads.put(id, thread);
            thread.start();                 // start(), never run()
        }
        return "Response simulation for " + id + " started.";
    }

    public boolean isSimulationActive(String incidentId) {
        synchronized (activeThreads) {
            return activeThreads.containsKey(incidentId);
        }
    }

    public int activeCount() {
        synchronized (activeThreads) {
            return activeThreads.size();
        }
    }

    /** Interrupts every running simulation (used when the application exits). */
    public void interruptAll() {
        synchronized (activeThreads) {
            for (Thread t : activeThreads.values()) {
                t.interrupt();
            }
        }
    }


    public String save(String prefix) {
        String p = requireText("File prefix", prefix);
        manager.saveState(p);
        return "State saved to " + p + "_units.csv and " + p + "_incidents.csv.";
    }

    public String load(String prefix) {
        String p = requireText("File prefix", prefix);
        // Policy: Load replaces every unit and incident object, which would
        // pull the rug from under running response threads, so it is refused
        // while any simulation is active. Save is allowed: saveState() is
        // synchronized, so it writes a consistent snapshot (a running
        // incident is saved as ASSIGNED; simulations themselves are not saved).
        int running = activeCount();
        if (running > 0) {
            throw new IllegalStateException("Cannot load while " + running
                    + " response simulation(s) are running. Wait for them to finish.");
        }
        String printed = capture(() -> manager.loadState(p));
        return printed + "State loaded from " + p + "_units.csv and "
                + p + "_incidents.csv.";
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Runs an action and returns whatever it printed to System.out. */
    private String capture(Runnable action) {
        return OutputCapture.run(action);
    }

    private String requireText(String label, String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " cannot be empty.");
        }
        String t = text.trim();
        if (t.contains(",")) {
            throw new IllegalArgumentException(label + " cannot contain commas.");
        }
        return t;
    }

    private double parseDouble(String label, String text, double min, boolean inclusive) {
        double v;
        try {
            v = Double.parseDouble(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(label + " must be a number.");
        }
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            throw new IllegalArgumentException(label + " must be a finite number.");
        }
        if (inclusive ? v < min : v <= min) {
            throw new IllegalArgumentException(label + " must be "
                    + (inclusive ? "at least " : "greater than ") + min + ".");
        }
        return v;
    }

    private int parseInt(String label, String text, int min, int max) {
        int v;
        try {
            v = Integer.parseInt(text.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(label + " must be a whole number.");
        }
        if (v < min || v > max) {
            throw new IllegalArgumentException(label + " must be between "
                    + min + " and " + (max == Integer.MAX_VALUE ? "a large value" : max) + ".");
        }
        return v;
    }
}
