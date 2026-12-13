import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Jendela utama: kolom fungsi di kiri, grafik di kanan. */
public class GraphWindow extends JFrame {
    private static final String[] EXAMPLES = {"x^3 - 4x", "2sin(x)", "", ""};
    private static final Color INK = new Color(0x14275E);
    private static final Color SIDE = new Color(0xF7F9FD);

    private final JTextField[] fields = new JTextField[GraphPanel.COLORS.length];
    private final JLabel[] messages = new JLabel[GraphPanel.COLORS.length];
    private final GraphPanel.Curve[] drawn = new GraphPanel.Curve[GraphPanel.COLORS.length];
    private final GraphPanel graph = new GraphPanel(this::showRoots);

    public GraphWindow() {
        super("GraphCLI");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(sidebar(), BorderLayout.WEST);
        add(graph, BorderLayout.CENTER);
        readFunctions();
        pack();
        setMinimumSize(new Dimension(720, 560));
        setLocationRelativeTo(null);
    }

    private JPanel sidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDE);
        side.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        side.setPreferredSize(new Dimension(300, 640));

        side.add(text("GraphCLI", 22, Font.BOLD));
        side.add(Box.createVerticalStrut(16));
        for (int i = 0; i < GraphPanel.COLORS.length; i++) {
            JLabel name = text("y" + (i + 1) + " =", 13, Font.BOLD);
            name.setForeground(GraphPanel.COLORS[i]);
            side.add(name);
            side.add(Box.createVerticalStrut(4));

            fields[i] = new JTextField(EXAMPLES[i]);
            fields[i].setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
            fields[i].setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            fields[i].setPreferredSize(new Dimension(260, 34));
            fields[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            fields[i].getAccessibleContext().setAccessibleName("Function y" + (i + 1));
            fields[i].getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    readFunctions();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    readFunctions();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    readFunctions();
                }
            });
            side.add(fields[i]);

            messages[i] = text(" ", 12, Font.PLAIN);
            messages[i].setVerticalAlignment(JLabel.TOP);
            messages[i].setPreferredSize(new Dimension(260, 40));
            messages[i].setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            side.add(Box.createVerticalStrut(4));
            side.add(messages[i]);
            side.add(Box.createVerticalStrut(6));
        }

        side.add(Box.createVerticalGlue());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        buttons.add(button("+", "Zoom in", () -> graph.zoomCenter(1.4)));
        buttons.add(button("−", "Zoom out", () -> graph.zoomCenter(1 / 1.4)));
        buttons.add(button("Reset", "Back to the starting view", graph::resetView));
        buttons.add(button("Save PNG", "Save the graph as an image", this::savePng));
        side.add(buttons);
        return side;
    }

    private static JLabel text(String s, int size, int style) {
        JLabel label = new JLabel(s);
        label.setFont(new Font(Font.SANS_SERIF, style, size));
        label.setForeground(INK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JButton button(String label, String tip, Runnable action) {
        JButton b = new JButton(label);
        b.setToolTipText(tip);
        b.setFocusPainted(false);
        b.addActionListener(e -> action.run());
        return b;
    }

    /** Dipanggil setiap kali isi kolom berubah. */
    private void readFunctions() {
        List<GraphPanel.Curve> curves = new ArrayList<>();
        for (int i = 0; i < fields.length; i++) {
            drawn[i] = null;
            messages[i].setText(" ");
            if (fields[i].getText().trim().isEmpty()) continue;
            try {
                DoubleUnaryOperator f = Expression.parse(fields[i].getText());
                drawn[i] = new GraphPanel.Curve(GraphPanel.COLORS[i], f);
                curves.add(drawn[i]);
            } catch (IllegalArgumentException e) {
                messages[i].setText(html(e.getMessage()));
            }
        }
        graph.setCurves(curves);
    }

    private void showRoots() {
        for (int i = 0; i < drawn.length; i++) {
            if (drawn[i] == null) continue;
            messages[i].setText(html(RootFinder.describe(drawn[i].roots)));
        }
    }

    /** Label Swing hanya bisa pindah baris kalau isinya HTML, jadi tanda khususnya diamankan dulu. */
    private static String html(String s) {
        return "<html>" + s.replace("&", "&amp;").replace("<", "&lt;") + "</html>";
    }

    private void savePng() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("graph.png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) file = new File(file.getPath() + ".png");
        if (file.exists() && JOptionPane.showConfirmDialog(this, "Replace " + file.getName() + "?", "File already exists",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        try {
            ImageIO.write(graph.toImage(), "png", file);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "The image could not be saved: " + e.getMessage(), "Save PNG", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // tampilan bawaan Java tetap bisa dipakai
            }
            new GraphWindow().setVisible(true);
        });
    }
}
