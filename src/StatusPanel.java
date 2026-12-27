import Dispatch.DispatchManager;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * VIEW: custom AWT drawing component.
 *
 * Draws three bars: Available Units, Busy Units, Open Incidents.
 * The numbers are read from the DispatchManager every time the component
 * is painted, so it never holds its own copy of the model state. The frame
 * calls repaint() after every operation that can change the model.
 */
public class StatusPanel extends JPanel {

    private static final String[] LABELS = {"Available", "Busy", "Open Inc."};
    private static final Color[] COLOURS = {
            new Color(46, 160, 67),    // available - green
            new Color(219, 150, 20),   // busy      - amber
            new Color(201, 52, 52)     // open      - red
    };

    private final DispatchManager manager;

    public StatusPanel(DispatchManager manager) {
        this.manager = manager;
        setPreferredSize(new Dimension(260, 190));
        setBackground(Color.WHITE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // values come straight from the model
        int available = manager.getAvailableUnits().size();
        int busy = manager.getUnitCount() - available;
        int open = manager.getIncidentsByStatus("OPEN").size();
        int[] values = {available, busy, open};

        int max = 1;
        for (int v : values) {
            max = Math.max(max, v);
        }

        int w = getWidth();
        int h = getHeight();

        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        g2.drawString("System Status", 10, 18);

        int top = 40;                 // room for value labels above tallest bar
        int baseY = h - 28;           // baseline for bars
        int maxBarHeight = baseY - top;
        int slot = (w - 20) / 3;
        int barWidth = slot - 20;

        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(Color.GRAY);
        g2.drawLine(10, baseY, w - 10, baseY);

        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < 3; i++) {
            int barHeight = (int) Math.round((double) values[i] / max * maxBarHeight);
            int x = 10 + i * slot + 10;
            int y = baseY - barHeight;

            g2.setColor(COLOURS[i]);
            g2.fillRect(x, y, barWidth, barHeight);
            g2.setColor(Color.DARK_GRAY);
            g2.drawRect(x, y, barWidth, barHeight);

            String value = String.valueOf(values[i]);
            g2.drawString(value, x + (barWidth - fm.stringWidth(value)) / 2, y - 5);
            g2.drawString(LABELS[i], x + (barWidth - fm.stringWidth(LABELS[i])) / 2, baseY + 16);
        }

        g2.dispose();
    }
}
