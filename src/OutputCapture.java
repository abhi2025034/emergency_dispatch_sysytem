import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

/**
 * Captures what Assignment 2 model code prints to System.out so it can be
 * shown in the GUI text area.
 *
 * System.out is one global object. Since Assignment 4 has several threads
 * (the Swing thread and the response threads) that may run model code that
 * prints, the redirect/restore must be one indivisible step; otherwise one
 * thread's output could be swallowed by another thread's buffer. Every
 * capture therefore holds the same lock.
 */
public final class OutputCapture {

    private static final Object LOCK = new Object();

    private OutputCapture() {
    }

    /** Runs an action and returns whatever it printed to System.out. */
    public static String run(Runnable action) {
        synchronized (LOCK) {
            PrintStream original = System.out;
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            PrintStream temp = new PrintStream(buffer, true);
            System.setOut(temp);
            try {
                action.run();
            } finally {
                System.setOut(original);
                temp.flush();
            }
            return buffer.toString();
        }
    }
}
