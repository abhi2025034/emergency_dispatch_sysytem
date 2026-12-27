import Dispatch.DispatchManager;

/**
 * The work done while a dispatched response unit handles its incident.
 *
 * One object = one response. It is run by its own Thread (started from the
 * GUI controller with thread.start(); run() is never called directly).
 *
 * It holds ONLY what it needs: the manager, the incident id, the delay and a
 * listener. It owns no unit/incident state and contains no dispatch or
 * resolution rules; the real work is done by DispatchManager.resolveIncident().
 *
 * run():
 *   1. report that handling started;
 *   2. Thread.sleep(delay) to simulate the handling period;
 *   3. ask the existing model to resolve the incident;
 *   4. tell the listener (the GUI schedules its refresh on the Swing thread).
 */
public class IncidentResponseTask implements Runnable {

    private final DispatchManager manager;
    private final String incidentId;
    private final int delayMillis;
    private final ResponseListener listener;

    public IncidentResponseTask(DispatchManager manager, String incidentId,
                                int delayMillis, ResponseListener listener) {
        this.manager = manager;
        this.incidentId = incidentId;
        this.delayMillis = delayMillis;
        this.listener = listener;
    }

    @Override
    public void run() {
        try {
            listener.started(incidentId, delayMillis);          // 1
            listener.handling(incidentId);

            Thread.sleep(delayMillis);                          // 2

            // 3: existing model logic; synchronized inside DispatchManager
            String printed = OutputCapture.run(() -> manager.resolveIncident(incidentId));
            listener.resolved(incidentId, printed);             // 4

        } catch (InterruptedException e) {
            // Interrupted while "working": stop without resolving. The
            // incident stays ASSIGNED and its unit stays busy, so the model
            // is still consistent and the response can be started again.
            // Restore the flag so code further up knows about the interrupt.
            Thread.currentThread().interrupt();
            listener.interrupted(incidentId);

        } catch (RuntimeException e) {
            // e.g. InvalidOperationException from the model
            String reason = e.getMessage() == null ? e.toString() : e.getMessage();
            listener.failed(incidentId, reason);

        } finally {
            listener.finished(incidentId);
        }
    }
}
