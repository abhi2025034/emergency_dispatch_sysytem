/**
 * Callbacks made by IncidentResponseTask from its BACKGROUND thread.
 *
 * The task knows nothing about Swing. The GUI implements this interface and
 * moves each callback onto the Swing event-dispatch thread with
 * SwingUtilities.invokeLater(...) before touching any component.
 */
public interface ResponseListener {

    /** The thread has started and is about to simulate handling. */
    void started(String incidentId, int delayMillis);

    /** Handling is under way (the simulated work is in progress). */
    void handling(String incidentId);

    /** The model has resolved the incident; printed is what the model printed. */
    void resolved(String incidentId, String printed);

    /** The simulation was interrupted; the incident was left ASSIGNED. */
    void interrupted(String incidentId);

    /** The model refused or failed to resolve the incident. */
    void failed(String incidentId, String reason);

    /** Always called last, whatever the outcome (success, interrupt or failure). */
    void finished(String incidentId);
}
