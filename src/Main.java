import Dispatch.DispatchManager;
import Incidents.FireIncident;
import Incidents.InfrastructureIncident;
import Incidents.Incident;
import Incidents.MedicalIncident;
import Incidents.PowerFailureIncident;
import Incidents.SearchIncident;
import Units.Ambulance;
import Units.FireEngine;
import Units.PowerRestorationUnit;
import Units.RepairVan;
import Units.ResponseUnit;
import Units.SearchDrone;

import java.util.Scanner;

public class Main {

    private static final Scanner in = new Scanner(System.in);
    private static final DispatchManager manager = new DispatchManager();


    public static void main(String[] args) {

        boolean running = true;

        while (running) {

            printMenu();

            int choice = readMenuChoice();

            try {

                switch (choice) {

                    case 1 -> addUnit();
                    case 2 -> removeUnit();
                    case 3 -> findUnit();
                    case 4 -> reportIncident();
                    case 5 -> removeIncident();
                    case 6 -> findIncident();
                    case 7 -> manager.displayAllUnits();
                    case 8 -> manager.displayAvailableUnits();
                    case 9 -> manager.displayAllIncidents();
                    case 10 -> manager.displayIncidentsByStatus(
                            readLine("Status (OPEN / ASSIGNED / RESOLVED): "));
                    case 11 -> manager.displayDispatchCandidates(
                            readId("Incident ID: "));
                    case 12 -> dispatch();
                    case 13 -> resolve();
                    case 14 -> manager.displayUnitsSortedByDistance();
                    case 15 -> manager.displayIncidentsSortedByPriority();
                    case 16 -> manager.displayDistinctCapabilities();
                    case 17 -> System.out.println(manager.generateReport());
                    case 18 -> {
                        manager.saveState(readPrefix());
                        System.out.println("State saved.");
                    }
                    case 19 -> {
                        manager.loadState(readPrefix());
                        System.out.println("State loaded.");
                    }
                    case 20 -> {
                        System.out.println("Exiting. Stay safe!");
                        running = false;
                    }
                    case 21 -> {
                        manager.refuelAll(
                                readDouble("Fuel amount in litres : ", 0, false));
                        System.out.println("Fuel-powered units refuelled.");
                    }
                    case 22 -> {
                        manager.rechargeAll(
                                readDouble("Recharge amount in units): ", 0, false));
                        System.out.println("Battery-powered units recharged.");
                    }
                    case 23 -> {
                        manager.refillAllWater(
                                readDouble("Water amount in litres): ", 0, false));
                        System.out.println("Water carriers refilled.");
                    }
                    case 24 -> {
                        manager.restockAllSupplies(
                                readInt("Supply units to add: ", 1, Integer.MAX_VALUE));
                        System.out.println("Supply carriers restocked.");
                    }
                    case 25 -> manager.displayUnserviceableIncidents();
                    default -> System.out.println(
                            "Please choose a number from 1 to 25.");
                }

            } catch (RuntimeException e) {

                // Recoverable error: report it and return to the menu.
                System.out.println("Error "
                        + e.getClass().getSimpleName()
                        + " " + e.getMessage());
            }
        }
    }

    //option

    private static void printMenu() {

        System.out.println();
        System.out.println("===========|EMERGENCY DISPATCH SYSTEM|================");
        System.out.println(" 1. Add Response Unit");
        System.out.println(" 2. Remove Response Unit");
        System.out.println(" 3. Find Response Unit");
        System.out.println(" 4. Report Incident");
        System.out.println(" 5. Remove Incident");
        System.out.println(" 6. Find Incident");
        System.out.println(" 7. List All Response Units");
        System.out.println(" 8. List Available Response Units");
        System.out.println(" 9. List All Incidents");
        System.out.println("10. List Incidents by Status");
        System.out.println("11. Preview Dispatch Candidates");
        System.out.println("12. Dispatch Incident");
        System.out.println("13. Resolve Incident");
        System.out.println("14. Display Units Sorted by Distance");
        System.out.println("15. Display Incidents Sorted by Priority");
        System.out.println("16. Display Distinct Capabilities");
        System.out.println("17. Generate System Report");
        System.out.println("18. Save State");
        System.out.println("19. Load State");
        System.out.println("20. Exit");
        System.out.println("21. Refuel Fuel-Powered Units");
        System.out.println("22. Recharge Battery-Powered Units");
        System.out.println("23. Refill Water Carriers");
        System.out.println("24. Restock Supply Carriers");
        System.out.println("25. Display Unserviceable Incidents");
        System.out.println("===========================================================");
    }

    private static int readMenuChoice() {

        String line = readLine("Enter choice: ").trim();

        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            System.out.println("Invalid input:" + line
                    + " is not a number.");
            return -1;
        }
    }
    // Response units

    private static void addUnit() {

        System.out.println("Unit types: 1. AMBULANCE  2. FIRE_ENGINE  "
                + "3. REPAIR_VAN  4. SEARCH_DRONE  5. POWER_UNIT");

        String type = normaliseType(readLine("Type: "));

        // Validate the type before asking for any other field.
        if (!(type.equals("1") || type.equals("AMBULANCE")
                || type.equals("2") || type.equals("FIRE_ENGINE")
                || type.equals("3") || type.equals("REPAIR_VAN")
                || type.equals("4") || type.equals("SEARCH_DRONE")
                || type.equals("5") || type.equals("POWER_UNIT"))) {

            System.out.println("Unsupported unit type.");
            return;
        }

        String id = readNewUnitId();
        String name = readText("Name: ");
        double speed = readDouble("Max speed in km/h: ", 0, false);

        ResponseUnit unit;

        switch (type) {

            case "1", "AMBULANCE" ->
                    unit = new Ambulance(id, name, speed, readTraffic());

            case "2", "FIRE_ENGINE" ->
                    unit = new FireEngine(id, name, speed, readTraffic());

            case "3", "REPAIR_VAN" ->
                    unit = new RepairVan(id, name, speed, readTraffic());

            case "4", "SEARCH_DRONE" ->
                    unit = new SearchDrone(id, name, speed);

            default ->
                    unit = new PowerRestorationUnit(id, name, speed);
        }

        manager.addUnit(unit);

        System.out.println("Response unit " + id + " added.");
    }

    private static void removeUnit() {

        String id = readId("Unit ID to remove: ");

        manager.removeUnit(id);

        System.out.println("Response unit " + id + " removed.");
    }

    private static void findUnit() {

        String id = readId("Unit ID: ");

        ResponseUnit unit = manager.findUnit(id);

        if (unit == null) {
            System.out.println("No response unit found with ID " + id + ".");
        } else {
            unit.displayInfo();
        }
    }

    private static void reportIncident() {

        System.out.println("Incident types: 1) MEDICAL  2) FIRE  "
                + "3) REPAIR  4) SEARCH  5) POWER");

        String type = normaliseType(readLine("Type: "));

        if (!(type.equals("1") || type.equals("MEDICAL")
                || type.equals("2") || type.equals("FIRE")
                || type.equals("3") || type.equals("REPAIR")
                || type.equals("4") || type.equals("SEARCH")
                || type.equals("5") || type.equals("POWER"))) {

            System.out.println("Unsupported incident type.");
            return;
        }

        String id = readNewIncidentId();
        String description = readText("Description: ");
        double distance = readDouble("Distance from base in km): ", 0, true);
        int severity = readInt("Severity (1-5): ", 1, 5);

        Incident incident;

        switch (type) {

            case "1", "MEDICAL" -> {
                int patients = readInt("Patient count: ", 0, Integer.MAX_VALUE);
                int critical = readInt("Critical patients 0-" + patients + ": ",
                        0, patients);
                incident = new MedicalIncident(id, description, distance,
                        severity, patients, critical);
            }

            case "2", "FIRE" -> {
                double area = readDouble("Affected area: ", 0, true);
                boolean hazmat = readBoolean("Hazardous material present? (y/n): ");
                incident = new FireIncident(id, description, distance,
                        severity, area, hazmat);
            }

            case "3", "REPAIR" -> {
                int users = readInt("Affected users: ", 0, Integer.MAX_VALUE);
                boolean critical = readBoolean("Critical service? (y/n): ");
                incident = new InfrastructureIncident(id, description, distance,
                        severity, users, critical);
            }

            case "4", "SEARCH" -> {
                int missing = readInt("Missing persons: ", 0, Integer.MAX_VALUE);
                double area = readDouble("Search area: ", 0, true);
                incident = new SearchIncident(id, description, distance,
                        severity, missing, area);
            }

            default -> {
                int users = readInt("Affected users: ", 0, Integer.MAX_VALUE);
                boolean facilities = readBoolean(
                        "Critical facilities affected? (y/n): ");
                double outage = readDouble("Outage duration in minutes: ", 0, true);
                incident = new PowerFailureIncident(id, description, distance,
                        severity, users, facilities, outage);
            }
        }

        manager.addIncident(incident);

        System.out.println("Incident " + id + " reported.");
    }

    private static void removeIncident() {

        String id = readId("Incident ID to remove: ");

        manager.removeIncident(id);

        System.out.println("Incident " + id + " removed.");
    }

    private static void findIncident() {

        String id = readId("Incident ID: ");

        Incident incident = manager.findIncident(id);

        if (incident == null) {
            System.out.println("No incident found with ID " + id + ".");
        } else {
            incident.displayInfo();
        }
    }


    // Dispatch

    private static void dispatch() {

        String id = readId("Incident ID to dispatch: ");

        ResponseUnit unit = manager.dispatchBestUnit(id);

        System.out.println("Incident " + id + " dispatched to unit "
                + unit.getId() + " (" + unit.getName() + ").");
    }
    //Resolve
    private static void resolve() {

        String id = readId("Incident ID to resolve: ");

        manager.resolveIncident(id);

        System.out.println("Incident " + id + " resolved.");
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);

        if (!in.hasNextLine()) {
            System.out.println();
            System.out.println("Input closed. Exiting.");
            System.exit(0);
        }

        return in.nextLine();
    }

    private static String readText(String prompt) {

        while (true) {

            String line = readLine(prompt).trim();

            if (!line.isEmpty()) {
                return line;
            }

            System.out.println("This field cannot be empty.");
        }
    }

    private static String readId(String prompt) {

        while (true) {

            String id = readLine(prompt).trim();

            if (id.isEmpty()) {
                System.out.println("ID cannot be empty.");
            } else if (id.contains(",")) {
                System.out.println("ID cannot contain commas.");
            } else {
                return id;
            }
        }
    }

    private static String readNewUnitId() {

        while (true) {

            String id = readId("Unit ID: ");

            if (manager.findUnit(id) == null) {
                return id;
            }

            System.out.println("A response unit with ID " + id
                    + " already exists. Choose another ID.");
        }
    }

    private static String readNewIncidentId() {

        while (true) {

            String id = readId("Incident ID: ");

            if (manager.findIncident(id) == null) {
                return id;
            }

            System.out.println("An incident with ID " + id
                    + " already exists. Choose another ID.");
        }
    }

    private static double readDouble(String prompt, double min,
                                     boolean inclusive) {

        while (true) {

            String line = readLine(prompt).trim();

            try {

                double value = Double.parseDouble(line);

                if (!Double.isFinite(value)) {
                    System.out.println("Please enter a finite number.");
                } else if (inclusive && value < min) {
                    System.out.println("Value must be at least " + min + ".");
                } else if (!inclusive && value <= min) {
                    System.out.println("Value must be greater than " + min + ".");
                } else {
                    return value;
                }

            } catch (NumberFormatException e) {
                System.out.println("'" + line + "' is not a valid number.");
            }
        }
    }

    private static int readInt(String prompt, int min, int max) {

        while (true) {

            String line = readLine(prompt).trim();

            try {

                int value = Integer.parseInt(line);

                if (value < min || value > max) {
                    System.out.println("Value must be between " + min
                            + " and " + (max == Integer.MAX_VALUE
                            ? "infinity" : String.valueOf(max)) + ".");
                } else {
                    return value;
                }

            } catch (NumberFormatException e) {
                System.out.println("'" + line + "' is not a valid whole number.");
            }
        }
    }

    private static boolean readBoolean(String prompt) {

        while (true) {

            String line = readLine(prompt).trim().toLowerCase();

            if (line.equals("y") || line.equals("yes") || line.equals("true")) {
                return true;
            }

            if (line.equals("n") || line.equals("no") || line.equals("false")) {
                return false;
            }

            System.out.println("Please answer y or n.");
        }
    }

    private static double readTraffic() {
        return readDouble("Traffic factor >= 1.0: ", 1.0, true);
    }

    private static String readPrefix() {

        String prefix = readLine("File prefix default 'emergency': ").trim();

        return prefix.isEmpty() ? "emergency" : prefix;
    }

    private static String normaliseType(String raw) {

        return raw.trim().toUpperCase().replace(' ', '_').replace('-', '_');
    }
}