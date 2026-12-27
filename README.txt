Advanced Programming CSE 201 - Assignment 4
Concurrent Emergency Response Control Centre
1. Student
   Name: Abhishek kumar       Roll number: 2025034

2. Compile (from the project folder that contains src/ and README.txt)
   Linux / macOS:
       javac -d out $(find src -name "*.java")
   Windows (PowerShell):
       javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName

3. Run
       java -cp out GUIMain
   (Old console program: java -cp out Main)

4. Working directory / packages
   Run both commands from the project folder. Save/Load use file prefixes
   relative to the working directory; prefix "sample" loads the supplied
   sample_units.csv / sample_incidents.csv. Default package plus the packages
   Units, Incidents, Dispatch, Capabilities, Exception (all under src/).
   JDK 17 or newer, standard library only.

5. Runnable class
   IncidentResponseTask implements Runnable (IncidentResponseTask.java).
   It holds only: the DispatchManager, the incident id, the delay in ms and a
   ResponseListener. It owns no unit/incident state and has no dispatch or
   resolution rules.

6. What happens in run()
   1. listener.started(...) / listener.handling(...)  -> "started" and
      "is being handled..." messages.
   2. Thread.sleep(delay) simulates the handling period.
   3. manager.resolveIncident(id): the EXISTING model logic (incident
      ASSIGNED->RESOLVED, unit available again, assignment cleared,
      completed count incremented, resources updated).
   4. listener.resolved(...) -> the GUI schedules its refresh.
   finally: listener.finished(...) always runs (unregisters the incident,
   refreshes the "Active responses" label).
   Dispatching is a separate, earlier step (Dispatch button ->
   dispatchBestUnit); the thread never chooses a unit.

7. How a response simulation is started
   Select/enter an incident ID, press "Start Response" (Dispatch box).
   MainFrame.onStartResponse() -> GuiController.startResponse():
     - incident must exist and be ASSIGNED (an OPEN or RESOLVED incident is
       rejected with a message);
     - Runnable task = new IncidentResponseTask(...);
       Thread thread = new Thread(task, "Response-<id>"); thread.start();
   The listener never calls task.run() directly; sleep happens only in the
   background thread, never in a Swing listener.

8. Simulated delay rule
   delay = 2000 ms + 1000 ms * incident severity
   (3 s for severity 1 ... 7 s for severity 5), see GuiController.delayFor().

9. Synchronization: where and why
   DispatchManager now uses ONE monitor (the manager object). The following
   methods are synchronized: addUnit, addIncident, removeUnit, removeIncident,
   findUnit, findIncident, getUnitCount, getIncidentCount, dispatchBestUnit,
   resolveIncident, loadState, saveState, generateReport, getAvailableUnits,
   getIncidentsByStatus, displayDispatchCandidates, displayAllUnits,
   displayAvailableUnits, displayAllIncidents, displayIncidentsByStatus.
   Reason:
     - resolveIncident/dispatchBestUnit change several related fields
       (incident status, unit availability, assigned id, completed count,
       resources) and must happen as one indivisible step;
     - the other methods iterate the two HashMaps or read unit/incident
       fields and must not see a half-finished update, or a map being
       rebuilt by loadState (which would otherwise risk a
       ConcurrentModificationException or an inconsistent display).
   Everything else (policy accessors, sorting helpers, resource-refill
   helpers, comparators) is deliberately NOT synchronized.
   Two small extra guards:
     - GuiController.activeThreads (the map of running simulations) is
       always accessed inside synchronized (activeThreads);
     - OutputCapture.run() holds a lock while System.out is redirected,
       because the model prints to System.out and several threads may call
       model code at once.

10. Preventing duplicate simulations
   GuiController keeps Map<String, Thread> activeThreads (incident id ->
   running thread). startResponse() checks and registers the id inside one
   synchronized block, so a second press of Start Response for an incident
   that is already running is rejected ("already running"). The entry is
   removed in finished() (in a finally block), so the response can be
   started again later if needed. The manual Resolve button is also refused
   for an incident whose simulation is running.

11. How the background thread refreshes Swing
   The task never touches Swing. MainFrame implements ResponseListener; each
   callback (called on the background thread) wraps its work in
   SwingUtilities.invokeLater(...). On the Swing thread it appends the
   message to the output area, re-reads the model to show the updated units
   and incidents, updates the status/"Active responses" labels and calls
   statusPanel.repaint() (the AWT bar chart).

12. InterruptedException
   run() catches InterruptedException around Thread.sleep: it restores the
   flag with Thread.currentThread().interrupt(), does NOT resolve the
   incident (it stays ASSIGNED and the unit stays busy, so the model is
   consistent and the response can be started again) and tells the GUI
   "interrupted". Other RuntimeExceptions from the model are reported through
   listener.failed(...) instead of killing the application. File > Exit
   interrupts every running simulation (GuiController.interruptAll()) before
   closing.

13. Save/Load policy while threads are active
   - Load is REFUSED while any simulation is running (it replaces all unit
     and incident objects the threads refer to). Wait for "Active responses:
     0".
   - Save is ALLOWED: saveState() is synchronized, so the files hold a
     consistent snapshot; a running incident is saved as ASSIGNED (the
     simulation itself is not saved). After loading such a file the incident
     is ASSIGNED and Start Response can be used again.

14. Reproducing the two-concurrent-response test
   Option A (fresh):
   1. Add Unit tab: AMBULANCE U01 (speed 60, traffic 1.0); FIRE_ENGINE U02
      (speed 50, traffic 1.0).
   2. Report Incident tab: MEDICAL I01 (distance 10, severity 3, patients 2,
      critical 1); FIRE I02 (distance 10, severity 3, area 100).
   3. Type I01 in Incident ID, press Start Response -> rejected (still OPEN).
   4. Dispatch I01, Dispatch I02 (both ASSIGNED, units unavailable).
   5. Start Response for I01, then quickly for I02. "Active responses: 2";
      the output area logs both threads; the status chart shows 2 Busy.
   6. Press Start Response for I02 again -> rejected (duplicate).
   7. While they run, press Show All Units / System Report (GUI stays
      responsive), try File > Load (refused).
   8. After ~3 s both finish: I01/I02 RESOLVED, U01/U02 available, completed
      counts 1, fuel/water reduced; the bars turn to 2 Available.
   Option B (sample data): File > Load, prefix "sample". I03 is already
   ASSIGNED to F01: Start Response on I03. Dispatch I02 (medical, goes to a
   free ambulance) and start it as well to see two overlap.

15. Assignment 3 features still present
   Forms for units/incidents (JComboBox, JSlider, JCheckBox), view/filter
   (radio buttons + ButtonGroup), Preview/Dispatch/Resolve, system report,
   AWT StatusPanel, File menu Load/Save/Exit, input validation. Layout:
   output area left, forms and controls right. MVC: model = Assignment 2
   classes; view = MainFrame + StatusPanel; controller = GuiController.

16. Persistence format
   Unchanged: <prefix>_units.csv and <prefix>_incidents.csv. File dialogs ask
   for the prefix (default "emergency").

17. Assumptions
   IDs/names/descriptions non-empty and without commas; max speed > 0,
   distance >= 0, traffic factor >= 1.0, severity 1-5. Traffic factor is
   disabled for SEARCH_DRONE and POWER_UNIT. Response threads are daemon
   threads so they never keep the JVM alive after exit.
