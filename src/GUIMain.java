import javax.swing.SwingUtilities;
public class GUIMain {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
