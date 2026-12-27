package Dispatch;

import Units.ResponseUnit;
import Incidents.Incident;
import Capabilities.FuelPowered;
import Capabilities.BatteryPowered;
import Capabilities.WaterCarrier;
import Capabilities.SupplyCarrier;

import Exception.DuplicateIdException;
import Exception.InvalidOperationException;
import Exception.NoSuitableUnitException;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;

import Units.*;
import Incidents.*;


public class DispatchManager {

    // THREAD-SAFETY NOTE (Assignment 4)
    // Background response threads call resolveIncident() while the Swing
    // thread may call dispatchBestUnit(), add units/incidents, load, save or
    // display. All of these touch the same two HashMaps and the same
    // unit/incident objects, so they are guarded by ONE monitor: this
    // DispatchManager. Marked synchronized are
    //   - the mutators, so the several related changes made by one operation
    //     (incident status, unit availability, assigned id, completed count,
    //     resources) happen as a single indivisible step;
    //   - the readers that iterate the maps or print object state, so they can
    //     never see a half-finished update (or a map being rebuilt by load).
    // Methods that only touch the policy or are not called concurrently are
    // deliberately left unsynchronized.

    private static final Comparator<ResponseUnit> UNIT_BY_ID =
            (a, b) -> a.getId().compareTo(b.getId());

    private static final Comparator<Incident> INCIDENT_BY_ID =
            (a, b) -> a.getId().compareTo(b.getId());

    private final HashMap<String, ResponseUnit> units = new HashMap<>();
    private final HashMap<String, Incident> incidents = new HashMap<>();

    private final Comparator<ResponseUnit> unitDistanceOrder =
            new UnitDistanceComparator();

    private final Comparator<Incident> incidentPriorityOrder =
            new IncidentPriorityComparator();

    private DispatchPolicy policy;

    public DispatchManager() {
        this(new DispatchPolicy());
    }

    public DispatchManager(DispatchPolicy policy) {

        if (policy == null) {
            throw new InvalidOperationException(
                    "Dispatch policy cannot be null.");
        }

        this.policy = policy;
    }

    public DispatchPolicy getPolicy() {
        return policy;
    }

    public void setPolicy(DispatchPolicy policy) {

        if (policy == null) {
            throw new InvalidOperationException(
                    "Dispatch policy cannot be null.");
        }

        this.policy = policy;
    }

    public synchronized int getUnitCount() {
        return units.size();
    }

    public synchronized int getIncidentCount() {
        return incidents.size();
    }

    //addunit
    public synchronized void addUnit(ResponseUnit unit) {

        if (unit == null) {
            throw new InvalidOperationException("Unit cannot be null.");
        }

        if (units.containsKey(unit.getId())) {
            throw new DuplicateIdException(
                    "A response unit with ID "
                            + unit.getId()
                            + " already exists.");
        }

        units.put(unit.getId(), unit);
    }
    //addincident
    public synchronized void addIncident(Incident incident) {

        if (incident == null) {
            throw new InvalidOperationException("Incident cannot be null.");
        }

        if (incidents.containsKey(incident.getId())) {
            throw new DuplicateIdException(
                    "An incident with ID "
                            + incident.getId()
                            + " already exists.");
        }

        incidents.put(incident.getId(), incident);
    }

    public synchronized ResponseUnit findUnit(String id) {
        return id == null ? null : units.get(id);
    }

    public synchronized Incident findIncident(String id) {
        return id == null ? null : incidents.get(id);
    }
    //remove unit

    public synchronized void removeUnit(String id) {

        ResponseUnit unit = findUnit(id);

        if (unit == null) {
            throw new InvalidOperationException(
                    "No response unit found with ID " + id + ".");
        }

        if (!unit.isAvailable()) {
            throw new InvalidOperationException(
                    "Cannot remove unit "
                            + id
                            + ": it is currently assigned to an incident.");
        }

        units.remove(id);
    }
    //remove incident
    public synchronized void removeIncident(String id) {

        Incident incident = findIncident(id);

        if (incident == null) {
            throw new InvalidOperationException(
                    "No incident found with ID " + id + ".");
        }

        if (incident.isAssigned()) {
            throw new InvalidOperationException(
                    "Cannot remove incident "
                            + id
                            + ": it is currently ASSIGNED.");
        }

        incidents.remove(id);
    }

    // hold reference to objects stored in the maps. They are ordered by ID so output is stable.


    public synchronized ArrayList<ResponseUnit> getAvailableUnits() {

        ArrayList<ResponseUnit> result = new ArrayList<>();

        for (ResponseUnit unit : units.values()) {

            if (unit.isAvailable()) {
                result.add(unit);
            }
        }

        Collections.sort(result, UNIT_BY_ID);

        return result;
    }

    public synchronized ArrayList<Incident> getIncidentsByStatus(String status) {

        if (status == null) {
            throw new InvalidOperationException("Status cannot be null.");
        }

        String wanted = status.trim().toUpperCase();

        if (!wanted.equals("OPEN")
                && !wanted.equals("ASSIGNED")
                && !wanted.equals("RESOLVED")) {

            throw new InvalidOperationException(
                    "Unknown status '" + status
                            + "'. Use OPEN, ASSIGNED or RESOLVED.");
        }

        ArrayList<Incident> result = new ArrayList<>();

        for (Incident incident : incidents.values()) {

            if (incident.getStatus().equalsIgnoreCase(wanted)) {
                result.add(incident);
            }
        }

        Collections.sort(result, INCIDENT_BY_ID);

        return result;
    }

    public HashSet<String> getDistinctCapabilities() {

        HashSet<String> capabilities = new HashSet<>();

        for (ResponseUnit unit : units.values()) {
            capabilities.add(unit.getCapability());
        }

        return capabilities;
    }

    // Sorted views


    public ArrayList<ResponseUnit> getUnitsSortedByDistance() {

        ArrayList<ResponseUnit> sorted = new ArrayList<>(units.values());

        Collections.sort(sorted, unitDistanceOrder);

        return sorted;
    }

    public ArrayList<Incident> getIncidentsSortedByPriority() {

        ArrayList<Incident> sorted = new ArrayList<>(incidents.values());

        Collections.sort(sorted, incidentPriorityOrder);

        return sorted;
    }

    private ArrayList<ResponseUnit> unitsById() {

        ArrayList<ResponseUnit> list = new ArrayList<>(units.values());

        Collections.sort(list, UNIT_BY_ID);

        return list;
    }

    private ArrayList<Incident> incidentsById() {

        ArrayList<Incident> list = new ArrayList<>(incidents.values());

        Collections.sort(list, INCIDENT_BY_ID);

        return list;
    }


    // Dispatch (


    public synchronized ResponseUnit dispatchBestUnit(String incidentId) {

        Incident incident = findIncident(incidentId);

        if (incident == null) {
            throw new InvalidOperationException(
                    "No incident found with ID " + incidentId + ".");
        }

        if (!incident.isOpen()) {
            throw new InvalidOperationException(
                    "Incident " + incidentId + " is not OPEN.");
        }

        ResponseUnit bestUnit = null;
        double bestScore = Double.POSITIVE_INFINITY;

        for (ResponseUnit candidate : units.values()) {

            if (!candidate.isAvailable()) {
                continue;
            }

            if (!candidate.canHandle(incident)) {
                continue;
            }

            if (!candidate.hasResourceFor(incident)) {
                continue;
            }

            double score =
                    candidate.calculateDispatchScore(incident, policy);

            // HashMap order is arbitrary, so the ID tie-break is what
            // makes the choice deterministic.
            boolean better =
                    bestUnit == null
                            || score < bestScore
                            || (score == bestScore
                            && candidate.getId()
                            .compareTo(bestUnit.getId()) < 0);

            if (better) {
                bestUnit = candidate;
                bestScore = score;
            }
        }

        if (bestUnit == null) {
            throw new NoSuitableUnitException(
                    "No suitable response unit is available for incident "
                            + incidentId + ".");
        }

        bestUnit.assignIncident(incident.getId());

        incident.assignUnit(bestUnit.getId());

        try {
            bestUnit.move(incident.getDistanceFromBase());
        } catch (RuntimeException e) {
            // keep the system consistent if the outbound trip fails
            bestUnit.releaseIncident();
            incident.restoreState("OPEN", null);
            throw e;
        }

        return bestUnit;
    }

    public synchronized void displayDispatchCandidates(String incidentId) {

        Incident incident = findIncident(incidentId);

        if (incident == null) {
            throw new InvalidOperationException(
                    "No incident found with ID " + incidentId + ".");
        }

        System.out.println("Incident: " + incident.getId());
        System.out.println("Description: " + incident.getDescription());
        System.out.println("Severity: " + incident.getSeverity());
        System.out.println("Required capability: "
                + incident.getRequiredCapability());

        if (!incident.isOpen()) {
            System.out.println("Note: incident is "
                    + incident.getStatus()
                    + ", so it cannot be dispatched (preview only).");
        }

        String bestId = null;
        double bestScore = Double.POSITIVE_INFINITY;

        for (ResponseUnit candidate : units.values()) {

            if (candidate.isAvailable()
                    && candidate.canHandle(incident)
                    && candidate.hasResourceFor(incident)) {

                double score =
                        candidate.calculateDispatchScore(incident, policy);

                boolean better =
                        bestId == null
                                || score < bestScore
                                || (score == bestScore
                                && candidate.getId()
                                .compareTo(bestId) < 0);

                if (better) {
                    bestScore = score;
                    bestId = candidate.getId();
                }
            }
        }

        // print in ID order so the trace is stable
        for (ResponseUnit candidate : unitsById()) {

            if (!candidate.isAvailable()) {

                System.out.println(
                        candidate.getId()
                                + " REJECTED Currently assigned");

            } else if (!candidate.canHandle(incident)) {

                System.out.println(
                        candidate.getId()
                                + " REJECTED Capability mismatch");

            } else if (!candidate.hasResourceFor(incident)) {

                System.out.println(
                        candidate.getId()
                                + " REJECTED Insufficient resources");

            } else {

                double score =
                        candidate.calculateDispatchScore(incident, policy);

                System.out.println(
                        candidate.getId()
                                + " ELIGIBLE Score = "
                                + String.format("%.2f", score));
            }
        }

        System.out.println(
                "Best candidate: "
                        + (bestId != null ? bestId : "none"));
    }

    public synchronized void resolveIncident(String incidentId) {

        Incident incident = findIncident(incidentId);

        if (incident == null) {
            throw new InvalidOperationException(
                    "No incident found with ID " + incidentId + ".");
        }

        if (!incident.isAssigned()) {
            throw new InvalidOperationException(
                    "Incident "
                            + incidentId
                            + " must be ASSIGNED before it can be resolved.");
        }

        ResponseUnit unit = findUnit(incident.getAssignedUnitId());

        if (unit == null) {
            throw new InvalidOperationException(
                    "Assigned unit for incident "
                            + incidentId
                            + " could not be found.");
        }

        unit.performWork(incident);

        unit.move(incident.getDistanceFromBase());

        unit.releaseIncident();

        unit.incrementCompletedIncidents();

        incident.resolve();
    }


    // Resource management

    public void refuelAll(double amount) {

        for (ResponseUnit unit : units.values()) {

            if (unit instanceof FuelPowered) {
                ((FuelPowered) unit).refuel(amount);
            }
        }
    }

    public void rechargeAll(double amount) {

        for (ResponseUnit unit : units.values()) {

            if (unit instanceof BatteryPowered) {
                ((BatteryPowered) unit).recharge(amount);
            }
        }
    }

    public void refillAllWater(double amount) {

        for (ResponseUnit unit : units.values()) {

            if (unit instanceof WaterCarrier) {
                ((WaterCarrier) unit).refillWater(amount);
            }
        }
    }

    public void restockAllSupplies(int amount) {

        for (ResponseUnit unit : units.values()) {

            if (unit instanceof SupplyCarrier) {
                ((SupplyCarrier) unit).loadSupplies(amount);
            }
        }
    }


    //Report


    public synchronized String generateReport() {

        int available = 0;
        int busy = 0;
        int totalCompleted = 0;
        double totalDistance = 0;

        ResponseUnit farthest = null;
        ResponseUnit mostCompleted = null;

        for (ResponseUnit u : units.values()) {

            if (u.isAvailable()) {
                available++;
            } else {
                busy++;
            }

            totalDistance += u.getTotalDistanceTravelled();
            totalCompleted += u.getCompletedIncidents();

            if (farthest == null
                    || unitDistanceOrder.compare(u, farthest) < 0) {
                farthest = u;
            }

            if (mostCompleted == null
                    || u.getCompletedIncidents()
                    > mostCompleted.getCompletedIncidents()
                    || (u.getCompletedIncidents()
                    == mostCompleted.getCompletedIncidents()
                    && u.getId().compareTo(mostCompleted.getId()) < 0)) {

                mostCompleted = u;
            }
        }

        int open = 0;
        int assigned = 0;
        int resolved = 0;
        int unresolvedHighSeverity = 0;
        int unserviceable = 0;

        Incident topOpen = null;

        for (Incident inc : incidents.values()) {

            if (inc.isOpen()) {

                open++;

                if (topOpen == null
                        || incidentPriorityOrder.compare(inc, topOpen) < 0) {
                    topOpen = inc;
                }

                if (!isServiceable(inc)) {
                    unserviceable++;
                }

            } else if (inc.isAssigned()) {
                assigned++;
            } else if (inc.isResolved()) {
                resolved++;
            }

            if (!inc.isResolved() && inc.getSeverity() >= 4) {
                unresolvedHighSeverity++;
            }
        }

        ArrayList<String> capabilities =
                new ArrayList<>(getDistinctCapabilities());

        Collections.sort(capabilities);

        StringBuilder sb = new StringBuilder();

        sb.append("================|SYSTEM REPORT|================\n");
        sb.append("Total response units: ").append(units.size()).append("\n");
        sb.append("Available response units: ").append(available).append("\n");
        sb.append("Busy response units: ").append(busy).append("\n");
        sb.append("Distinct response-unit capabilities: ")
                .append(capabilities).append("\n");
        sb.append("Total distance travelled: ").append(totalDistance).append("\n");
        sb.append("Total incidents completed: ").append(totalCompleted).append("\n");
        sb.append("Total incidents: ").append(incidents.size()).append("\n");
        sb.append("OPEN incidents: ").append(open).append("\n");
        sb.append("ASSIGNED incidents: ").append(assigned).append("\n");
        sb.append("RESOLVED incidents: ").append(resolved).append("\n");
        sb.append("Unresolved severity-4/5 incidents: ")
                .append(unresolvedHighSeverity).append("\n");
        sb.append("Highest-priority OPEN incident: ")
                .append(topOpen != null ? topOpen.getId() : "none").append("\n");
        sb.append("Unit with greatest distance travelled: ")
                .append(farthest != null
                        ? farthest.getId() + " ("
                        + farthest.getTotalDistanceTravelled() + " km)"
                        : "none").append("\n");
        sb.append("Top unit (most completed incidents): ")
                .append(mostCompleted != null ? mostCompleted.getId() : "none")
                .append("\n");
        sb.append("Currently unserviceable incidents: ")
                .append(unserviceable).append("\n");

        return sb.toString();
    }

    private boolean isServiceable(Incident incident) {

        for (ResponseUnit u : units.values()) {

            if (u.isAvailable()
                    && u.canHandle(incident)
                    && u.hasResourceFor(incident)) {

                return true;
            }
        }

        return false;
    }

    private boolean hasCapableAvailableUnit(Incident incident) {

        for (ResponseUnit u : units.values()) {

            if (u.isAvailable() && u.canHandle(incident)) {
                return true;
            }
        }

        return false;
    }

    public void displayUnserviceableIncidents() {

        System.out.println("Currently Unserviceable Incidents");

        boolean any = false;

        for (Incident inc : incidentsById()) {

            if (inc.isOpen() && !isServiceable(inc)) {

                any = true;

                String reason =
                        hasCapableAvailableUnit(inc)
                                ? "Insufficient resources"
                                : "No suitable available unit";

                System.out.println(
                        inc.getId()
                                + " "
                                + inc.getRequiredCapability()
                                + " "
                                + reason);
            }
        }

        if (!any) {
            System.out.println(
                    "All open incidents are currently serviceable.");
        }
    }


    public synchronized void saveState(String prefix) {

        try (PrintWriter unitWriter =
                     new PrintWriter(
                             new FileWriter(prefix + "_units.csv"))) {

            for (ResponseUnit unit : unitsById()) {
                unitWriter.println(unitToCsv(unit));
            }

        } catch (IOException e) {

            throw new InvalidOperationException(
                    "Failed to save units: " + e.getMessage());
        }

        try (PrintWriter incidentWriter =
                     new PrintWriter(
                             new FileWriter(prefix + "_incidents.csv"))) {

            for (Incident incident : incidentsById()) {
                incidentWriter.println(incidentToCsv(incident));
            }

        } catch (IOException e) {

            throw new InvalidOperationException(
                    "Failed to save incidents: " + e.getMessage());
        }
    }


    private String clean(String text) {

        return text == null
                ? ""
                : text.replace(',', ';').replace('\n', ' ');
    }


    private String assignedOrNone(String value) {

        return value == null
                ? "NONE"
                : value;
    }



    private String unitToCsv(ResponseUnit u) {

        if (u instanceof Ambulance a) {

            return String.join(",",
                    "AMBULANCE",
                    a.getId(),
                    clean(a.getName()),
                    String.valueOf(a.getMaxSpeed()),
                    String.valueOf(a.getTrafficFactor()),
                    String.valueOf(
                            a.getTotalDistanceTravelled()),
                    String.valueOf(a.isAvailable()),
                    assignedOrNone(
                            a.getAssignedIncidentId()),
                    String.valueOf(
                            a.getCompletedIncidents()),
                    String.valueOf(a.getFuelLevel()),
                    String.valueOf(
                            a.getCurrentPatients()));

        } else if (u instanceof FireEngine f) {

            return String.join(",",
                    "FIRE_ENGINE",
                    f.getId(),
                    clean(f.getName()),
                    String.valueOf(f.getMaxSpeed()),
                    String.valueOf(f.getTrafficFactor()),
                    String.valueOf(
                            f.getTotalDistanceTravelled()),
                    String.valueOf(f.isAvailable()),
                    assignedOrNone(
                            f.getAssignedIncidentId()),
                    String.valueOf(
                            f.getCompletedIncidents()),
                    String.valueOf(f.getFuelLevel()),
                    String.valueOf(f.getWaterLevel()));

        } else if (u instanceof RepairVan r) {

            return String.join(",",
                    "REPAIR_VAN",
                    r.getId(),
                    clean(r.getName()),
                    String.valueOf(r.getMaxSpeed()),
                    String.valueOf(r.getTrafficFactor()),
                    String.valueOf(
                            r.getTotalDistanceTravelled()),
                    String.valueOf(r.isAvailable()),
                    assignedOrNone(
                            r.getAssignedIncidentId()),
                    String.valueOf(
                            r.getCompletedIncidents()),
                    String.valueOf(r.getFuelLevel()),
                    String.valueOf(r.getSupplyLevel()));

        } else if (u instanceof SearchDrone d) {

            return String.join(",",
                    "SEARCH_DRONE",
                    d.getId(),
                    clean(d.getName()),
                    String.valueOf(d.getMaxSpeed()),
                    String.valueOf(
                            d.getTotalDistanceTravelled()),
                    String.valueOf(d.isAvailable()),
                    assignedOrNone(
                            d.getAssignedIncidentId()),
                    String.valueOf(
                            d.getCompletedIncidents()),
                    String.valueOf(d.getBatteryLevel()));
        } else if (u instanceof PowerRestorationUnit p) {

            return String.join(",",
                    "POWER_UNIT",
                    p.getId(),
                    clean(p.getName()),
                    String.valueOf(p.getMaxSpeed()),
                    String.valueOf(
                            p.getTotalDistanceTravelled()),
                    String.valueOf(p.isAvailable()),
                    assignedOrNone(
                            p.getAssignedIncidentId()),
                    String.valueOf(
                            p.getCompletedIncidents()),
                    String.valueOf(p.getBatteryLevel()));
        }

        throw new InvalidOperationException(
                "Unknown unit type for " + u.getId());
    }



    private String incidentToCsv(Incident inc) {

        if (inc instanceof MedicalIncident m) {

            return String.join(",",
                    "MEDICAL",
                    m.getId(),
                    clean(m.getDescription()),
                    String.valueOf(
                            m.getDistanceFromBase()),
                    String.valueOf(m.getSeverity()),
                    m.getStatus(),
                    assignedOrNone(
                            m.getAssignedUnitId()),
                    String.valueOf(
                            m.getPatientCount()),
                    String.valueOf(
                            m.getCriticalPatients()));

        } else if (inc instanceof FireIncident f) {

            return String.join(",",
                    "FIRE",
                    f.getId(),
                    clean(f.getDescription()),
                    String.valueOf(
                            f.getDistanceFromBase()),
                    String.valueOf(f.getSeverity()),
                    f.getStatus(),
                    assignedOrNone(
                            f.getAssignedUnitId()),
                    String.valueOf(
                            f.getAffectedArea()),
                    String.valueOf(
                            f.isHazardousMaterial()));

        } else if (inc instanceof InfrastructureIncident r) {

            return String.join(",",
                    "REPAIR",
                    r.getId(),
                    clean(r.getDescription()),
                    String.valueOf(
                            r.getDistanceFromBase()),
                    String.valueOf(r.getSeverity()),
                    r.getStatus(),
                    assignedOrNone(
                            r.getAssignedUnitId()),
                    String.valueOf(
                            r.getAffectedUsers()),
                    String.valueOf(
                            r.isCriticalService()));

        } else if (inc instanceof SearchIncident s) {

            return String.join(",",
                    "SEARCH",
                    s.getId(),
                    clean(s.getDescription()),
                    String.valueOf(
                            s.getDistanceFromBase()),
                    String.valueOf(s.getSeverity()),
                    s.getStatus(),
                    assignedOrNone(
                            s.getAssignedUnitId()),
                    String.valueOf(
                            s.getMissingPersons()),
                    String.valueOf(
                            s.getSearchArea()));

        } else if (inc instanceof PowerFailureIncident p) {

            return String.join(",",
                    "POWER",
                    p.getId(),
                    clean(p.getDescription()),
                    String.valueOf(
                            p.getDistanceFromBase()),
                    String.valueOf(p.getSeverity()),
                    p.getStatus(),
                    assignedOrNone(
                            p.getAssignedUnitId()),
                    String.valueOf(
                            p.getAffectedUsers()),
                    String.valueOf(
                            p.isCriticalFacilities()),
                    String.valueOf(
                            p.getOutageDuration()));
        }

        throw new InvalidOperationException(
                "Unknown incident type for "
                        + inc.getId());
    }





    public synchronized void loadState(String prefix) {

        if (prefix == null || prefix.trim().isEmpty()) {
            throw new InvalidOperationException(
                    "Save/load prefix cannot be empty.");
        }

        File unitFile = new File(prefix + "_units.csv");
        File incidentFile = new File(prefix + "_incidents.csv");

        if (!unitFile.exists()) {
            throw new InvalidOperationException(
                    "Unit state file not found: " + unitFile.getName());
        }

        if (!incidentFile.exists()) {
            throw new InvalidOperationException(
                    "Incident state file not found: "
                            + incidentFile.getName());
        }

        // keep a backup so a failed load does not wipe the current state
        HashMap<String, ResponseUnit> oldUnits = new HashMap<>(units);
        HashMap<String, Incident> oldIncidents = new HashMap<>(incidents);

        units.clear();
        incidents.clear();

        try {

            loadUnits(unitFile.getPath());
            loadIncidents(incidentFile.getPath());

        } catch (RuntimeException e) {

            units.clear();
            incidents.clear();
            units.putAll(oldUnits);
            incidents.putAll(oldIncidents);

            throw e;
        }
    }


    private void loadUnits(String filename) {

        try (BufferedReader reader =
                     new BufferedReader(
                             new FileReader(filename))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                try {

                    String[] f =
                            line.split(",");

                    String type = f[0];

                    ResponseUnit unit = null;

                    String assignedIncidentId =
                            f[7].equals("NONE")
                                    ? null
                                    : f[7];


                    switch (type) {

                        case "AMBULANCE" -> {

                            Ambulance a =
                                    new Ambulance(
                                            f[1],
                                            f[2],
                                            Double.parseDouble(f[3]),
                                            Double.parseDouble(f[4]));

                            a.restoreState(
                                    Double.parseDouble(f[5]),
                                    Boolean.parseBoolean(f[6]),
                                    assignedIncidentId,
                                    Integer.parseInt(f[8]));

                            a.restoreResources(
                                    Double.parseDouble(f[9]),
                                    Integer.parseInt(f[10]));

                            unit = a;
                        }


                        case "FIRE_ENGINE" -> {

                            FireEngine fe =
                                    new FireEngine(
                                            f[1],
                                            f[2],
                                            Double.parseDouble(f[3]),
                                            Double.parseDouble(f[4]));

                            fe.restoreState(
                                    Double.parseDouble(f[5]),
                                    Boolean.parseBoolean(f[6]),
                                    assignedIncidentId,
                                    Integer.parseInt(f[8]));

                            fe.restoreResources(
                                    Double.parseDouble(f[9]),
                                    Double.parseDouble(f[10]));

                            unit = fe;
                        }


                        case "REPAIR_VAN" -> {

                            RepairVan rv =
                                    new RepairVan(
                                            f[1],
                                            f[2],
                                            Double.parseDouble(f[3]),
                                            Double.parseDouble(f[4]));

                            rv.restoreState(
                                    Double.parseDouble(f[5]),
                                    Boolean.parseBoolean(f[6]),
                                    assignedIncidentId,
                                    Integer.parseInt(f[8]));

                            rv.restoreResources(
                                    Double.parseDouble(f[9]),
                                    Integer.parseInt(f[10]));

                            unit = rv;
                        }


                        case "SEARCH_DRONE" -> {

                            String assignedId =
                                    f[6].equals("NONE")
                                            ? null
                                            : f[6];

                            SearchDrone sd =
                                    new SearchDrone(
                                            f[1],
                                            f[2],
                                            Double.parseDouble(f[3]));

                            sd.restoreState(
                                    Double.parseDouble(f[4]),
                                    Boolean.parseBoolean(f[5]),
                                    assignedId,
                                    Integer.parseInt(f[7]));

                            sd.restoreResources(
                                    Double.parseDouble(f[8]));

                            unit = sd;
                        }


                        case "POWER_UNIT" -> {

                            String assignedId =
                                    f[6].equals("NONE")
                                            ? null
                                            : f[6];

                            PowerRestorationUnit pu =
                                    new PowerRestorationUnit(
                                            f[1],
                                            f[2],
                                            Double.parseDouble(f[3]));

                            pu.restoreState(
                                    Double.parseDouble(f[4]),
                                    Boolean.parseBoolean(f[5]),
                                    assignedId,
                                    Integer.parseInt(f[7]));

                            pu.restoreResources(
                                    Double.parseDouble(f[8]));

                            unit = pu;
                        }


                        default -> {

                            System.out.println(
                                    "Skipping unknown unit type: "
                                            + type);

                            continue;
                        }
                    }

                    addUnit(unit);


                } catch (DuplicateIdException e) {

                    System.out.println(
                            "Skipping duplicate unit ID: "
                                    + line);

                } catch (Exception e) {

                    System.out.println(
                            "Skipping malformed unit record: "
                                    + line
                                    + " ("
                                    + e.getMessage()
                                    + ")");
                }
            }

        } catch (IOException e) {

            throw new InvalidOperationException(
                    "Failed to load units: "
                            + e.getMessage());
        }
    }



    private void loadIncidents(String filename) {

        try (BufferedReader reader =
                     new BufferedReader(
                             new FileReader(filename))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                try {

                    String[] f =
                            line.split(",");

                    String type = f[0];

                    String status = f[5];

                    String assignedUnitId =
                            f[6].equals("NONE")
                                    ? null
                                    : f[6];

                    Incident incident = null;


                    switch (type) {

                        case "MEDICAL" ->

                                incident =
                                        new MedicalIncident(
                                                f[1],
                                                f[2],
                                                Double.parseDouble(f[3]),
                                                Integer.parseInt(f[4]),
                                                Integer.parseInt(f[7]),
                                                Integer.parseInt(f[8]));


                        case "FIRE" ->

                                incident =
                                        new FireIncident(
                                                f[1],
                                                f[2],
                                                Double.parseDouble(f[3]),
                                                Integer.parseInt(f[4]),
                                                Double.parseDouble(f[7]),
                                                Boolean.parseBoolean(f[8]));


                        case "REPAIR" ->

                                incident =
                                        new InfrastructureIncident(
                                                f[1],
                                                f[2],
                                                Double.parseDouble(f[3]),
                                                Integer.parseInt(f[4]),
                                                Integer.parseInt(f[7]),
                                                Boolean.parseBoolean(f[8]));


                        case "SEARCH" ->

                                incident =
                                        new SearchIncident(
                                                f[1],
                                                f[2],
                                                Double.parseDouble(f[3]),
                                                Integer.parseInt(f[4]),
                                                Integer.parseInt(f[7]),
                                                Double.parseDouble(f[8]));


                        case "POWER" ->

                                incident =
                                        new PowerFailureIncident(
                                                f[1],
                                                f[2],
                                                Double.parseDouble(f[3]),
                                                Integer.parseInt(f[4]),
                                                Integer.parseInt(f[7]),
                                                Boolean.parseBoolean(f[8]),
                                                Double.parseDouble(f[9]));


                        default -> {

                            System.out.println(
                                    "Skipping unknown incident type: "
                                            + type);

                            continue;
                        }
                    }

                    incident.restoreState(
                            status,
                            assignedUnitId);

                    addIncident(incident);


                } catch (DuplicateIdException e) {

                    System.out.println(
                            "Skipping duplicate incident ID: "
                                    + line);

                } catch (Exception e) {

                    System.out.println(
                            "Skipping malformed incident record: "
                                    + line
                                    + " ("
                                    + e.getMessage()
                                    + ")");
                }
            }

        } catch (IOException e) {

            throw new InvalidOperationException(
                    "Failed to load incidents: "
                            + e.getMessage());
        }
    }


    public synchronized void displayAllUnits() {

        if (units.isEmpty()) {
            System.out.println("No response units available.");
            return;
        }

        displayUnitList(unitsById());
    }

    public synchronized void displayAvailableUnits() {

        ArrayList<ResponseUnit> available = getAvailableUnits();

        if (available.isEmpty()) {
            System.out.println("No response units are currently available.");
            return;
        }

        displayUnitList(available);
    }

    private void displayUnitList(ArrayList<ResponseUnit> list) {

        int n = 1;

        for (ResponseUnit unit : list) {

            System.out.println();
            System.out.println(" UNIT " + n);

            unit.displayInfo();

            n++;
        }
    }

    public synchronized void displayAllIncidents() {

        if (incidents.isEmpty()) {
            System.out.println("No incidents available.");
            return;
        }

        displayIncidentList(incidentsById());
    }

    public synchronized void displayIncidentsByStatus(String status) {

        ArrayList<Incident> matching = getIncidentsByStatus(status);

        if (matching.isEmpty()) {
            System.out.println("No incidents with status "
                    + status.trim().toUpperCase() + ".");
            return;
        }

        displayIncidentList(matching);
    }

    private void displayIncidentList(ArrayList<Incident> list) {

        int n = 1;

        for (Incident incident : list) {

            System.out.println();
            System.out.println("INCIDENT " + n);

            incident.displayInfo();

            n++;
        }
    }

    public void displayUnitsSortedByDistance() {

        if (units.isEmpty()) {
            System.out.println("No response units available.");
            return;
        }

        System.out.println("Units by distance travelled (highest first)");

        int rank = 1;

        for (ResponseUnit u : getUnitsSortedByDistance()) {

            System.out.println(String.format(
                    "%2d. %-6s %-22s %-18s %9.2f km  %s",
                    rank,
                    u.getId(),
                    u.getName(),
                    u.getClass().getSimpleName(),
                    u.getTotalDistanceTravelled(),
                    u.isAvailable() ? "AVAILABLE" : "BUSY"));

            rank++;
        }
    }

    public void displayIncidentsSortedByPriority() {

        if (incidents.isEmpty()) {
            System.out.println("No incidents available.");
            return;
        }

        System.out.println(
                "Incidents by priority (highest first, then nearest, then ID)");

        int rank = 1;

        for (Incident i : getIncidentsSortedByPriority()) {

            System.out.println(String.format(
                    "%2d. %-6s %-9s priority %7.2f  distance %8.2f km  "
                            + "severity %d  %s  %s",
                    rank,
                    i.getId(),
                    i.getRequiredCapability(),
                    i.getPriorityWeight(),
                    i.getDistanceFromBase(),
                    i.getSeverity(),
                    i.getStatus(),
                    i.getDescription()));

            rank++;
        }
    }

    public void displayDistinctCapabilities() {

        ArrayList<String> capabilities =
                new ArrayList<>(getDistinctCapabilities());

        if (capabilities.isEmpty()) {
            System.out.println("No capabilities (no response units registered).");
            return;
        }

        Collections.sort(capabilities);

        System.out.println("Distinct capabilities ("
                + capabilities.size() + "): " + capabilities);
    }
}