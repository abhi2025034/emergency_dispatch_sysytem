import Capabilities.BatteryPowered;
import Capabilities.FuelPowered;
import Capabilities.PatientCarrier;
import Capabilities.SupplyCarrier;
import Capabilities.WaterCarrier;
import Dispatch.DispatchManager;
import Dispatch.DispatchPolicy;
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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashSet;

/**
 * Automated checks for the Emergency Dispatch assignment.
 *
 * Run from the project root (same place you run Main):
 *     java -cp out TestRunner      (or just run it from IntelliJ)
 *
 * Assumptions (from the assignment text):
 *   - every unit starts with FULL fuel / battery / water / supplies
 *   - the default DispatchPolicy uses the spec values
 *   - the method names used by DispatchManager in your project
 *     (e.g. hasResourceFor) are the ones called here
 */
public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    private static final double EPS = 1e-6;

    interface Body {
        void run() throws Exception;
    }

    // ------------------------------------------------------------------
    // Tiny test framework (no collections, no libraries)
    // ------------------------------------------------------------------

    private static void test(String name, Body body) {

        System.out.println();
        System.out.println("=== " + name + " ===");

        try {
            body.run();
        } catch (Throwable t) {
            fail("unexpected exception: " + t);
        }
    }

    private static void check(String what, boolean ok) {

        if (ok) {
            passed++;
            System.out.println("  PASS  " + what);
        } else {
            fail(what);
        }
    }

    private static void fail(String what) {
        failed++;
        System.out.println("  FAIL  " + what);
    }

    private static void checkNum(String what, double expected, double actual) {

        boolean ok = Math.abs(expected - actual) < EPS;

        check(what + " (expected " + expected + ", got " + actual + ")", ok);
    }

    /** Passes if body throws. If exceptionName is non-null it must match the class name. */
    private static void expectThrows(String what, String exceptionName, Body body) {

        try {
            body.run();
            fail(what + " - expected an exception but none was thrown");
        } catch (Throwable t) {

            if (exceptionName == null
                    || t.getClass().getSimpleName().equals(exceptionName)) {

                check(what + " -> " + t.getClass().getSimpleName(), true);

            } else {
                fail(what + " - expected " + exceptionName
                        + " but got " + t.getClass().getSimpleName());
            }
        }
    }

    private static String capture(Body body) {

        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        System.setOut(new PrintStream(buffer));

        try {
            body.run();
        } catch (Exception e) {
            System.setOut(original);
            throw new RuntimeException(e);
        } finally {
            System.setOut(original);
        }

        return buffer.toString();
    }

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    /** U02 is deliberately added BEFORE U01 so tie-breaks can't rely on insertion order. */
    private static DispatchManager fleet() {

        DispatchManager m = new DispatchManager();

        m.addUnit(new Ambulance("U02", "Medic Two", 60, 1.0));
        m.addUnit(new Ambulance("U01", "Medic One", 60, 1.0));
        m.addUnit(new Ambulance("U03", "Medic Three", 40, 1.0));
        m.addUnit(new FireEngine("F01", "Fire One", 50, 1.2));
        m.addUnit(new RepairVan("R01", "Repair One", 50, 1.0));
        m.addUnit(new SearchDrone("D01", "Drone One", 80));

        return m;
    }

    private static Incident medical(String id, double dist, int sev,
                                    int patients, int critical) {
        return new MedicalIncident(id, "Medical " + id, dist, sev,
                patients, critical);
    }

    // ------------------------------------------------------------------
    // main
    // ------------------------------------------------------------------

    public static void main(String[] args) {

        test("T1  Heterogeneous array + overridden methods", () -> {

            ResponseUnit[] arr = {
                    new Ambulance("A", "a", 60, 1.0),
                    new FireEngine("F", "f", 50, 1.2),
                    new RepairVan("R", "r", 50, 1.0),
                    new SearchDrone("D", "d", 80)
            };

            check("ambulance capability MEDICAL",
                    arr[0].getCapability().equals("MEDICAL"));
            check("fire engine capability FIRE",
                    arr[1].getCapability().equals("FIRE"));
            check("repair van capability REPAIR",
                    arr[2].getCapability().equals("REPAIR"));
            check("drone capability SEARCH",
                    arr[3].getCapability().equals("SEARCH"));

            checkNum("ambulance arrival 100km @60", 100.0 / 60,
                    arr[0].estimateArrivalTime(100));
            checkNum("fire engine arrival uses traffic 1.2", 100.0 / 50 * 1.2,
                    arr[1].estimateArrivalTime(100));
            checkNum("drone arrival is x0.85", 100.0 / 80 * 0.85,
                    arr[3].estimateArrivalTime(100));
        });

        test("T2  Duplicate ID", () -> {

            DispatchManager m = fleet();

            expectThrows("duplicate unit ID", "DuplicateIdException",
                    () -> m.addUnit(new Ambulance("U01", "Clone", 60, 1.0)));

            m.addIncident(medical("I01", 10, 2, 1, 0));

            expectThrows("duplicate incident ID", "DuplicateIdException",
                    () -> m.addIncident(medical("I01", 10, 2, 1, 0)));
        });

        test("T3  Dynamic storage (no fixed capacity)", () -> {

            DispatchManager m = new DispatchManager();

            for (int i = 0; i < 500; i++) {
                m.addUnit(new Ambulance("U" + i, "Unit " + i, 60, 1.0));
                m.addIncident(medical("I" + i, 10, 2, 1, 0));
            }

            check("500 units stored", m.getUnitCount() == 500);
            check("500 incidents stored", m.getIncidentCount() == 500);
            check("direct lookup of U499", m.findUnit("U499") != null);
            check("direct lookup of I250", m.findIncident("I250") != null);

            expectThrows("null unit", null, () -> m.addUnit(null));
            expectThrows("null incident", null, () -> m.addIncident(null));
        });

        test("T4  Removal from the middle (shifting)", () -> {

            DispatchManager m = fleet();      // U02 U01 U03 F01 R01 D01

            m.removeUnit("U01");              // remove from the middle

            check("count is now 5", m.getUnitCount() == 5);
            check("U01 gone", m.findUnit("U01") == null);
            check("U02 still there", m.findUnit("U02") != null);
            check("U03 still there", m.findUnit("U03") != null);
            check("F01 still there", m.findUnit("F01") != null);
            check("D01 (last) still there", m.findUnit("D01") != null);

            m.removeUnit("U02");              // remove the first
            m.removeUnit("D01");              // remove the last

            check("count is now 3", m.getUnitCount() == 3);
            check("U03 still findable", m.findUnit("U03") != null);

            expectThrows("remove non-existent unit", null,
                    () -> m.removeUnit("NOPE"));

            m.addIncident(medical("I01", 10, 2, 1, 0));
            m.addIncident(medical("I02", 10, 2, 1, 0));
            m.addIncident(medical("I03", 10, 2, 1, 0));

            m.removeIncident("I02");

            check("incident count is 2", m.getIncidentCount() == 2);
            check("I02 gone", m.findIncident("I02") == null);
            check("I03 shifted but findable", m.findIncident("I03") != null);
        });

        test("T5  Search", () -> {

            DispatchManager m = fleet();

            check("existing unit found", m.findUnit("F01") != null
                    && m.findUnit("F01").getId().equals("F01"));
            check("missing unit -> null", m.findUnit("ZZZ") == null);

            m.addIncident(medical("I01", 10, 2, 1, 0));

            check("existing incident found", m.findIncident("I01") != null);
            check("missing incident -> null", m.findIncident("ZZZ") == null);
        });

        test("T6  Dispatch picks the LOWER score", () -> {

            DispatchManager m = new DispatchManager();

            m.addUnit(new Ambulance("U03", "slow", 40, 1.0));  // added first
            m.addUnit(new Ambulance("U01", "fast", 60, 1.0));

            Incident i1 = medical("I01", 30, 3, 2, 1);          // weight 21
            m.addIncident(i1);

            checkNum("U01 score = 30min - 21", 9.0,
                    m.findUnit("U01").calculateDispatchScore(i1, m.getPolicy()));
            checkNum("U03 score = 45min - 21", 24.0,
                    m.findUnit("U03").calculateDispatchScore(i1, m.getPolicy()));

            ResponseUnit chosen = m.dispatchBestUnit("I01");

            check("U01 chosen", chosen.getId().equals("U01"));
        });

        test("T7  Tie -> lexicographically smaller ID", () -> {

            DispatchManager m = fleet();      // U02 inserted before U01

            Incident i1 = medical("I01", 30, 3, 2, 1);
            m.addIncident(i1);

            double s1 = m.findUnit("U01").calculateDispatchScore(i1, m.getPolicy());
            double s2 = m.findUnit("U02").calculateDispatchScore(i1, m.getPolicy());

            check("U01 and U02 really tie", s1 == s2);

            String out = capture(() -> m.displayDispatchCandidates("I01"));

            check("preview: U03 eligible", out.contains("U03 ELIGIBLE"));
            check("preview: fire engine rejected for capability",
                    out.contains("F01 REJECTED Capability mismatch"));
            check("preview: best candidate is U01",
                    out.contains("Best candidate: U01"));
            check("preview did NOT dispatch (still OPEN)", i1.isOpen());

            ResponseUnit chosen = m.dispatchBestUnit("I01");

            check("dispatch chose U01 over U02", chosen.getId().equals("U01"));
            check("incident now ASSIGNED", i1.isAssigned());
            check("incident remembers U01", "U01".equals(i1.getAssignedUnitId()));
            check("unit remembers I01", "I01".equals(chosen.getAssignedIncidentId()));
            check("unit no longer available", !chosen.isAvailable());
        });

        test("T8  Insufficient travel resource (fuel / battery)", () -> {

            DispatchManager m = fleet();

            // 600 km each way = 1200 km = 100 L > 80 L capacity
            Incident far = medical("I03", 600, 1, 1, 0);
            m.addIncident(far);

            check("ambulance rejects (fuel)", !m.findUnit("U01").hasResourceFor(far));
            expectThrows("dispatch fails", "NoSuitableUnitException",
                    () -> m.dispatchBestUnit("I03"));
            check("far incident stays OPEN", far.isOpen());

            // 60 + 15 + 60 = 135 > 100 battery
            Incident farSearch = new SearchIncident("S9", "Far search", 100, 2, 1, 10);
            m.addIncident(farSearch);

            check("drone rejects (battery)", !m.findUnit("D01").hasResourceFor(farSearch));

            // positive control: 12 + 15 + 12 = 39 <= 100
            Incident nearSearch = new SearchIncident("S8", "Near search", 20, 2, 1, 10);

            check("drone accepts near search", m.findUnit("D01").hasResourceFor(nearSearch));
        });

        test("T9  Insufficient operational resource", () -> {

            DispatchManager m = fleet();

            Incident tooMany = medical("I10", 10, 2, 5, 0);       // capacity 4
            check("ambulance rejects 5 patients", !m.findUnit("U01").hasResourceFor(tooMany));
            check("ambulance accepts 4 patients",
                    m.findUnit("U01").hasResourceFor(medical("I11", 10, 2, 4, 0)));

            Incident hugeFire = new FireIncident("F10", "Huge fire", 10, 5, 10000, false); // 3500 L
            check("fire engine rejects 3500 L", !m.findUnit("F01").hasResourceFor(hugeFire));
            check("fire engine accepts small fire",
                    m.findUnit("F01").hasResourceFor(
                            new FireIncident("F11", "Small fire", 10, 2, 100, false)));

            Incident hugeRepair = new InfrastructureIncident("R10", "Blackout", 10, 5, 20000, true); // 45 units
            check("repair van rejects 45 supplies", !m.findUnit("R01").hasResourceFor(hugeRepair));
            check("repair van accepts small repair",
                    m.findUnit("R01").hasResourceFor(
                            new InfrastructureIncident("R11", "Lamp", 10, 2, 1000, false)));
        });

        test("T10 Busy unit is ignored", () -> {

            DispatchManager m = fleet();

            m.addIncident(medical("I01", 30, 3, 2, 1));
            m.addIncident(medical("I02", 30, 3, 2, 1));

            ResponseUnit first = m.dispatchBestUnit("I01");

            check("first dispatch is U01", first.getId().equals("U01"));

            String out = capture(() -> m.displayDispatchCandidates("I02"));

            check("U01 shown as Currently assigned",
                    out.contains("U01 REJECTED Currently assigned"));

            ResponseUnit second = m.dispatchBestUnit("I02");

            check("second dispatch skips busy U01 -> U02", second.getId().equals("U02"));

            expectThrows("re-dispatching an ASSIGNED incident", null,
                    () -> m.dispatchBestUnit("I01"));
        });

        test("T11 Unserviceable incidents", () -> {

            DispatchManager m = new DispatchManager();

            m.addUnit(new Ambulance("U01", "only ambulance", 60, 1.0));
            m.addIncident(new SearchIncident("S1", "Lost hiker", 20, 2, 1, 10));

            String out = capture(m::displayUnserviceableIncidents);

            check("S1 listed", out.contains("S1"));
            check("reason: No suitable available unit",
                    out.contains("No suitable available unit"));
            check("report counts 1 unserviceable",
                    m.generateReport().contains("Currently unserviceable incidents: 1"));

            // capable unit exists but lacks resources
            DispatchManager m2 = fleet();
            m2.addIncident(new FireIncident("F10", "Huge fire", 10, 5, 10000, false));

            String out2 = capture(m2::displayUnserviceableIncidents);

            check("reason: Insufficient resources", out2.contains("Insufficient resources"));

            // all serviceable
            DispatchManager m3 = fleet();
            m3.addIncident(medical("I01", 10, 2, 1, 0));

            check("serviceable message",
                    capture(m3::displayUnserviceableIncidents)
                            .contains("All open incidents are currently serviceable"));
        });

        test("T12 Resolution - ambulance", () -> {

            DispatchManager m = fleet();

            Incident i1 = medical("I01", 30, 3, 2, 1);
            m.addIncident(i1);

            FuelPowered fuel = (FuelPowered) m.findUnit("U01");

            double fuelBefore = fuel.getFuelLevel();

            check("ambulance starts with fuel", fuelBefore > 0);

            expectThrows("resolve an OPEN incident", null,
                    () -> m.resolveIncident("I01"));

            m.dispatchBestUnit("I01");

            expectThrows("remove an assigned unit", null, () -> m.removeUnit("U01"));
            expectThrows("remove an assigned incident", null, () -> m.removeIncident("I01"));

            m.resolveIncident("I01");

            ResponseUnit u = m.findUnit("U01");

            checkNum("fuel used = 60 km / 12 = 5 L", fuelBefore - 5, fuel.getFuelLevel());
            check("patients cleared", ((PatientCarrier) u).getCurrentPatients() == 0);
            check("unit available again", u.isAvailable());
            check("assigned incident cleared", u.getAssignedIncidentId() == null);
            check("completed incidents = 1", u.getCompletedIncidents() == 1);
            checkNum("distance travelled = 60", 60.0, u.getTotalDistanceTravelled());
            check("incident RESOLVED", i1.isResolved());
            check("incident still remembers handler U01", "U01".equals(i1.getAssignedUnitId()));

            expectThrows("resolve twice", null, () -> m.resolveIncident("I01"));
        });

        test("T12b Resolution - fire engine / repair van / drone consume resources", () -> {

            DispatchManager m = fleet();

            // Fire: workload 300*2 + 0.2*100 = 620 L ; fuel 20 km / 5 = 4 L
            m.addIncident(new FireIncident("F1", "Warehouse fire", 10, 2, 100, false));

            WaterCarrier water = (WaterCarrier) m.findUnit("F01");
            FuelPowered fe = (FuelPowered) m.findUnit("F01");
            double w0 = water.getWaterLevel();
            double f0 = fe.getFuelLevel();

            check("fire dispatched to F01", m.dispatchBestUnit("F1").getId().equals("F01"));
            m.resolveIncident("F1");

            checkNum("water used 620", w0 - 620, water.getWaterLevel());
            checkNum("fire engine fuel used 4", f0 - 4, fe.getFuelLevel());
            check("fire engine completed 1", m.findUnit("F01").getCompletedIncidents() == 1);

            // Repair: workload ceil(2 + 1000/500) = 4
            m.addIncident(new InfrastructureIncident("R1", "Power line", 10, 2, 1000, false));

            SupplyCarrier supplies = (SupplyCarrier) m.findUnit("R01");
            int s0 = supplies.getSupplyLevel();

            check("repair dispatched to R01", m.dispatchBestUnit("R1").getId().equals("R01"));
            m.resolveIncident("R1");

            check("supplies used 4", supplies.getSupplyLevel() == s0 - 4);

            // Drone: 12 + 15 + 12 = 39
            m.addIncident(new SearchIncident("S1", "Lost hiker", 20, 2, 1, 10));

            BatteryPowered battery = (BatteryPowered) m.findUnit("D01");
            double b0 = battery.getBatteryLevel();

            check("search dispatched to D01", m.dispatchBestUnit("S1").getId().equals("D01"));
            m.resolveIncident("S1");

            checkNum("battery used 39", b0 - 39, battery.getBatteryLevel());
            check("drone available again", m.findUnit("D01").isAvailable());
        });

        test("T13 Redispatch after return to service", () -> {

            DispatchManager m = fleet();

            m.addIncident(medical("I01", 30, 3, 2, 1));
            m.addIncident(medical("I02", 30, 3, 2, 1));

            m.dispatchBestUnit("I01");
            m.resolveIncident("I01");

            ResponseUnit again = m.dispatchBestUnit("I02");

            check("returned unit U01 can be dispatched again", again.getId().equals("U01"));

            m.resolveIncident("I02");

            check("U01 completed 2 incidents", m.findUnit("U01").getCompletedIncidents() == 2);
        });

        test("T14 Persistence (save -> fresh manager -> load)", () -> {

            String prefix = "testrun_tmp";

            try {

                DispatchManager a = fleet();

                a.addIncident(medical("I01", 30, 3, 2, 1));
                a.addIncident(medical("I02", 12.5, 4, 1, 1));
                a.addIncident(new FireIncident("F1", "Warehouse, east side", 10, 2, 100, true));
                a.addIncident(new SearchIncident("S1", "Lost hiker", 20, 2, 1, 10));
                a.addIncident(new PowerFailureIncident("P1", "Grid down", 15, 4, 3000, true, 6.5));

                a.dispatchBestUnit("I01");        // U01 stays ASSIGNED
                a.dispatchBestUnit("F1");
                a.resolveIncident("F1");          // F01 completed = 1, water used

                a.saveState(prefix);

                DispatchManager b = new DispatchManager();

                b.loadState(prefix);

                check("6 units restored", b.getUnitCount() == 6);
                check("5 incidents restored", b.getIncidentCount() == 5);

                ResponseUnit u1 = b.findUnit("U01");

                check("U01 still busy", u1 != null && !u1.isAvailable());
                check("U01 still assigned to I01", "I01".equals(u1.getAssignedIncidentId()));

                ResponseUnit f01 = b.findUnit("F01");

                check("F01 completed count restored", f01.getCompletedIncidents() == 1);
                checkNum("F01 water level restored",
                        ((WaterCarrier) a.findUnit("F01")).getWaterLevel(),
                        ((WaterCarrier) f01).getWaterLevel());
                checkNum("F01 distance restored",
                        a.findUnit("F01").getTotalDistanceTravelled(),
                        f01.getTotalDistanceTravelled());
                checkNum("U01 fuel restored",
                        ((FuelPowered) a.findUnit("U01")).getFuelLevel(),
                        ((FuelPowered) u1).getFuelLevel());

                check("I01 ASSIGNED to U01 restored",
                        b.findIncident("I01").isAssigned()
                                && "U01".equals(b.findIncident("I01").getAssignedUnitId()));
                check("F1 RESOLVED restored", b.findIncident("F1").isResolved());
                check("comma in description survived",
                        b.findIncident("F1").getDescription().startsWith("Warehouse"));

                Incident p1 = b.findIncident("P1");

                check("power incident restored with right subtype",
                        p1 instanceof PowerFailureIncident);
                checkNum("power incident priority weight same",
                        a.findIncident("P1").getPriorityWeight(), p1.getPriorityWeight());

                check("full report identical after reload",
                        a.generateReport().equals(b.generateReport()));

                // malformed records must not crash the load
                try (FileWriter w = new FileWriter(prefix + "_units.csv", true)) {
                    w.write("AMBULANCE,BAD\nGARBAGE,1,2,3\nFIRE_ENGINE,X1,n,abc,1.0\n");
                }

                DispatchManager c = new DispatchManager();

                c.loadState(prefix);

                check("malformed lines skipped, good lines kept", c.getUnitCount() == 6);

                // duplicate ID record: copy the first saved line and append it
                String firstLine;

                try (java.io.BufferedReader r =
                             new java.io.BufferedReader(
                                     new java.io.FileReader(prefix + "_units.csv"))) {
                    firstLine = r.readLine();
                }

                try (FileWriter w = new FileWriter(prefix + "_units.csv", true)) {
                    w.write(firstLine + "\n");
                }

                DispatchManager d = new DispatchManager();

                d.loadState(prefix);

                check("duplicate-ID record skipped (still 6 units)", d.getUnitCount() == 6);

                expectThrows("loading a missing prefix", null,
                        () -> new DispatchManager().loadState("no_such_prefix_xyz"));

            } finally {
                new File(prefix + "_units.csv").delete();
                new File(prefix + "_incidents.csv").delete();
            }
        });

        test("A2-4 getAvailableUnits (ArrayList query)", () -> {

            DispatchManager m = fleet();

            ArrayList<ResponseUnit> all = m.getAvailableUnits();

            check("all 6 units available", all.size() == 6);

            m.addIncident(medical("I01", 30, 3, 2, 1));
            m.dispatchBestUnit("I01");                      // U01 becomes busy

            ArrayList<ResponseUnit> now = m.getAvailableUnits();

            check("5 units available after a dispatch", now.size() == 5);

            boolean busyListed = false;
            boolean sameReferences = true;

            for (ResponseUnit u : now) {

                if (u.getId().equals("U01")) {
                    busyListed = true;
                }

                if (u != m.findUnit(u.getId())) {
                    sameReferences = false;
                }
            }

            check("busy U01 not in list", !busyListed);
            check("list holds the stored objects (same references)", sameReferences);
            check("earlier list is a snapshot, not live", all.size() == 6);
        });

        test("A2-4b getIncidentsByStatus (ArrayList query)", () -> {

            DispatchManager m = fleet();

            m.addIncident(medical("I01", 30, 3, 2, 1));
            m.addIncident(medical("I02", 30, 3, 2, 1));
            m.addIncident(new FireIncident("F1", "Fire", 10, 2, 100, false));

            m.dispatchBestUnit("I01");
            m.dispatchBestUnit("I02");
            m.resolveIncident("I01");

            ArrayList<Incident> open = m.getIncidentsByStatus("OPEN");
            ArrayList<Incident> assigned = m.getIncidentsByStatus("assigned");
            ArrayList<Incident> resolved = m.getIncidentsByStatus("RESOLVED");

            check("1 OPEN (F1)", open.size() == 1 && open.get(0).getId().equals("F1"));
            check("1 ASSIGNED (I02)", assigned.size() == 1 && assigned.get(0).getId().equals("I02"));
            check("1 RESOLVED (I01)", resolved.size() == 1 && resolved.get(0).getId().equals("I01"));
            check("result refers to stored object", open.get(0) == m.findIncident("F1"));

            expectThrows("unknown status", null, () -> m.getIncidentsByStatus("DONE"));
        });

        test("A2-5 getDistinctCapabilities (HashSet)", () -> {

            DispatchManager m = fleet();             // 3 ambulances + 3 other types

            HashSet<String> caps = m.getDistinctCapabilities();

            check("3 ambulances give ONE MEDICAL entry, 4 capabilities in total",
                    caps.size() == 4);
            check("contains MEDICAL", caps.contains("MEDICAL"));
            check("contains FIRE", caps.contains("FIRE"));
            check("contains REPAIR", caps.contains("REPAIR"));
            check("contains SEARCH", caps.contains("SEARCH"));

            m.addUnit(new Ambulance("U04", "Another", 60, 1.0));

            check("another ambulance adds nothing", m.getDistinctCapabilities().size() == 4);

            m.addUnit(new PowerRestorationUnit("P01", "Grid Crew", 50));

            check("extension unit adds POWER automatically",
                    m.getDistinctCapabilities().size() == 5
                            && m.getDistinctCapabilities().contains("POWER"));

            m.removeUnit("P01");

            check("POWER disappears when its only unit is removed",
                    !m.getDistinctCapabilities().contains("POWER"));
        });

        test("A2-6 Units sorted by distance (descending, ID tie-break)", () -> {

            DispatchManager m = fleet();             // U02 U01 U03 F01 R01 D01

            m.addIncident(medical("I1", 30, 3, 2, 1));
            m.addIncident(medical("I2", 30, 3, 2, 1));
            m.addIncident(new FireIncident("F1", "Fire", 10, 2, 100, false));
            m.addIncident(new SearchIncident("S1", "Hiker", 20, 2, 1, 10));

            m.dispatchBestUnit("I1");                 // U01
            m.dispatchBestUnit("I2");                 // U02
            m.dispatchBestUnit("F1");                 // F01
            m.dispatchBestUnit("S1");                 // D01

            m.resolveIncident("I1");                  // U01 = 60
            m.resolveIncident("I2");                  // U02 = 60  (tie with U01)
            m.resolveIncident("F1");                  // F01 = 20
            m.resolveIncident("S1");                  // D01 = 40

            ArrayList<ResponseUnit> sorted = m.getUnitsSortedByDistance();

            String order = "";

            for (ResponseUnit u : sorted) {
                order += u.getId() + " ";
            }

            // 60,60 (tie -> U01 then U02), 40, 20, then 0,0 (tie -> R01 then U03)
            check("order is U01 U02 D01 F01 R01 U03 (got " + order.trim() + ")",
                    order.trim().equals("U01 U02 D01 F01 R01 U03"));

            // the manager's own storage must not have been reordered
            check("lookup still works after sorting", m.findUnit("U03") != null);

            ArrayList<ResponseUnit> again = m.getUnitsSortedByDistance();

            check("sorting returns a new list each time", again != sorted);
        });

        test("A2-7 Incidents sorted by priority (desc, distance asc, ID asc)", () -> {

            DispatchManager m = new DispatchManager();

            // medical weight = 6*severity + 3*critical
            m.addIncident(medical("I03", 30, 3, 2, 1));      // 21, 30 km
            m.addIncident(medical("I02", 10, 3, 2, 1));      // 21, 10 km
            m.addIncident(medical("I01", 10, 3, 2, 1));      // 21, 10 km  (ties I02 fully)
            m.addIncident(medical("I04", 50, 5, 1, 0));      // 30
            m.addIncident(new FireIncident("F1", "Small fire", 5, 1, 10, false)); // 7

            ArrayList<Incident> sorted = m.getIncidentsSortedByPriority();

            String order = "";

            for (Incident i : sorted) {
                order += i.getId() + " ";
            }

            check("order is I04 I01 I02 I03 F1 (got " + order.trim() + ")",
                    order.trim().equals("I04 I01 I02 I03 F1"));
        });

        test("A2-8 Dispatch is deterministic whatever the insertion order", () -> {

            DispatchManager forward = new DispatchManager();
            DispatchManager backward = new DispatchManager();

            for (int i = 1; i <= 9; i++) {
                forward.addUnit(new Ambulance("U0" + i, "a", 60, 1.0));
            }

            for (int i = 9; i >= 1; i--) {
                backward.addUnit(new Ambulance("U0" + i, "a", 60, 1.0));
            }

            forward.addIncident(medical("I01", 30, 3, 2, 1));
            backward.addIncident(medical("I01", 30, 3, 2, 1));

            check("forward insertion picks U01",
                    forward.dispatchBestUnit("I01").getId().equals("U01"));
            check("backward insertion also picks U01",
                    backward.dispatchBestUnit("I01").getId().equals("U01"));
        });

        test("T15 Individual extension (power failure)", () -> {

            DispatchManager m = fleet();

            m.addUnit(new PowerRestorationUnit("P01", "Grid Crew", 50));

            ResponseUnit crew = m.findUnit("P01");

            check("capability POWER", crew.getCapability().equals("POWER"));
            check("crew is BatteryPowered", crew instanceof BatteryPowered);

            // successful dispatch: small, close outage
            Incident small = new PowerFailureIncident("PX1", "Street outage", 10, 2, 100, false, 1.0);
            m.addIncident(small);

            check("crew has resources for small outage", crew.hasResourceFor(small));
            check("other units cannot handle POWER incident",
                    !m.findUnit("U01").canHandle(small)
                            && !m.findUnit("D01").canHandle(small));

            ResponseUnit chosen = m.dispatchBestUnit("PX1");

            check("successful dispatch -> P01", chosen.getId().equals("P01"));

            BatteryPowered cells = (BatteryPowered) crew;
            double before = cells.getBatteryLevel();

            m.resolveIncident("PX1");

            check("cells consumed on resolve", cells.getBatteryLevel() < before);
            check("crew available again", crew.isAvailable());
            check("crew completed 1", crew.getCompletedIncidents() == 1);
            check("incident resolved", small.isResolved());

            check("extension capability appears in HashSet",
                    m.getDistinctCapabilities().contains("POWER"));

            boolean inSorted = false;

            for (ResponseUnit u : m.getUnitsSortedByDistance()) {
                if (u.getId().equals("P01")) {
                    inSorted = true;
                }
            }

            check("extension unit appears in sorted view", inSorted);
            check("extension incident appears in OPEN/RESOLVED queries",
                    m.getIncidentsByStatus("RESOLVED").size() == 1);

            // unsuccessful dispatch: 1000 km away needs 1000 cells > 120 capacity
            Incident far = new PowerFailureIncident("PX2", "Remote grid", 1000, 2, 100, false, 1.0);
            m.addIncident(far);

            check("crew rejects far outage", !crew.hasResourceFor(far));
            expectThrows("dispatch fails", "NoSuitableUnitException",
                    () -> m.dispatchBestUnit("PX2"));
            check("far incident stays OPEN", far.isOpen());

            // persistence of the new unit type
            m.saveState("testrun_pw");

            try {
                DispatchManager b = new DispatchManager();
                b.loadState("testrun_pw");

                check("POWER_UNIT restored", b.findUnit("P01") instanceof PowerRestorationUnit);
                checkNum("crew battery restored", cells.getBatteryLevel(),
                        ((BatteryPowered) b.findUnit("P01")).getBatteryLevel());
            } finally {
                new File("testrun_pw_units.csv").delete();
                new File("testrun_pw_incidents.csv").delete();
            }
        });

        test("V   Validation and exceptions", () -> {

            expectThrows("empty unit ID", null, () -> new Ambulance("", "x", 60, 1.0));
            expectThrows("empty unit name", null, () -> new Ambulance("U1", "", 60, 1.0));
            expectThrows("zero speed", null, () -> new Ambulance("U1", "x", 0, 1.0));
            expectThrows("traffic factor < 1.0", null, () -> new Ambulance("U1", "x", 60, 0.5));

            expectThrows("severity 6", null, () -> medical("X", 10, 6, 1, 0));
            expectThrows("severity 0", null, () -> medical("X", 10, 0, 1, 0));
            expectThrows("critical > patients", null, () -> medical("X", 10, 2, 1, 2));

            Ambulance amb = new Ambulance("U1", "x", 60, 1.0);

            expectThrows("negative distance move", null, () -> amb.move(-5));
            expectThrows("move beyond fuel (2000 km)", null, () -> amb.move(2000));
            expectThrows("negative refuel", null, () -> amb.refuel(-1));
            expectThrows("zero refuel", null, () -> amb.refuel(0));
            expectThrows("board more than capacity", null, () -> amb.boardPatients(5));
            expectThrows("release more than present", null, () -> amb.releasePatients(1));

            amb.assignIncident("I1");

            expectThrows("assign an already assigned unit", null,
                    () -> amb.assignIncident("I2"));

            expectThrows("dispatch non-existent incident", null,
                    () -> fleet().dispatchBestUnit("NOPE"));
        });

        test("R   Interface-based bulk operations (refuelAll etc.)", () -> {

            DispatchManager m = fleet();

            m.addIncident(medical("I01", 30, 3, 2, 1));
            m.addIncident(new SearchIncident("S1", "Lost hiker", 20, 2, 1, 10));

            m.dispatchBestUnit("I01");
            m.resolveIncident("I01");
            m.dispatchBestUnit("S1");
            m.resolveIncident("S1");

            m.refuelAll(1000);
            m.rechargeAll(1000);
            m.refillAllWater(100000);
            m.restockAllSupplies(1000);

            FuelPowered a = (FuelPowered) m.findUnit("U01");
            BatteryPowered d = (BatteryPowered) m.findUnit("D01");

            check("fuel never exceeds capacity", a.getFuelLevel() <= a.getFuelCapacity() + EPS);
            check("battery never exceeds capacity", d.getBatteryLevel() <= d.getBatteryCapacity() + EPS);
            check("water never exceeds capacity",
                    ((WaterCarrier) m.findUnit("F01")).getWaterLevel()
                            <= ((WaterCarrier) m.findUnit("F01")).getWaterCapacity() + EPS);
            check("supplies never exceed capacity",
                    ((SupplyCarrier) m.findUnit("R01")).getSupplyLevel()
                            <= ((SupplyCarrier) m.findUnit("R01")).getSupplyCapacity());

            String report = m.generateReport();

            check("report mentions totals", report.contains("Total response units: 6"));
            check("report has total incidents", report.contains("Total incidents: 2"));
            check("report lists capabilities", report.contains("Distinct response-unit capabilities: [FIRE, MEDICAL, REPAIR, SEARCH]"));
            check("report names farthest unit", report.contains("Unit with greatest distance travelled: U01"));
            check("report counts RESOLVED", report.contains("RESOLVED incidents: 2"));
        });

        System.out.println();
        System.out.println("=================================================");
        System.out.println(" PASSED: " + passed + "    FAILED: " + failed);
        System.out.println("=================================================");

        System.exit(failed == 0 ? 0 : 1);
    }
}
