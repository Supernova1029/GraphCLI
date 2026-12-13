import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import javax.swing.JPanel;

/** Bidang koordinat: menggambar grafik, bisa digeser dan diperbesar. */
public class GraphPanel extends JPanel {
    static final Color[] COLORS = {new Color(0x2F55E7), new Color(0xE0352B), new Color(0x0E9F6E), new Color(0xC2410C)};
    private static final Color GRID = new Color(0xE4EAF7);
    private static final Color AXIS = new Color(0x14275E);
    private static final Color LABEL = new Color(0x55618A);

    /** Satu fungsi yang digambar. */
    public static class Curve {
        public final Color color;
        public final DoubleUnaryOperator f;
        public List<Double> roots = new ArrayList<>();

        public Curve(Color color, DoubleUnaryOperator f) {
            this.color = color;
            this.f = f;
        }
    }

    private List<Curve> curves = new ArrayList<>();
    private double centerX = 0;
    private double centerY = 0;
    private double scaleX = 50; // piksel per satu satuan
    private double scaleY = 50;
    private Point mouse;
    private Point dragFrom;
    private final Runnable onChange;

    /** onChange dipanggil setiap kali daftar akar dihitung ulang. */
    public GraphPanel(Runnable onChange) {
        this.onChange = onChange;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(820, 640));
        setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));

        MouseAdapter input = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragFrom = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragFrom = null;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragFrom == null) return;
                centerX = limit(centerX - (e.getX() - dragFrom.x) / scaleX);
                centerY = limit(centerY + (e.getY() - dragFrom.y) / scaleY);
                dragFrom = e.getPoint();
                mouse = e.getPoint();
                refresh();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                mouse = e.getPoint();
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                mouse = null;
                repaint();
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                zoom(Math.pow(1.15, -e.getPreciseWheelRotation()), e.getX(), e.getY());
            }
        };
        addMouseListener(input);
        addMouseMotionListener(input);
        addMouseWheelListener(input);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                refresh();
            }
        });
    }

    public void setCurves(List<Curve> curves) {
        this.curves = curves;
        refresh();
    }

    public List<Curve> getCurves() {
        return curves;
    }

    public void resetView() {
        centerX = 0;
        centerY = 0;
        scaleX = 50;
        scaleY = 50;
        refresh();
    }

    /** Mengatur ukuran dan rentangnya langsung, dipakai saat menggambar tanpa jendela. */
    public void setView(int width, int height, double[] x, double[] y) {
        setSize(width, height);
        scaleX = width / (x[1] - x[0]);
        scaleY = height / (y[1] - y[0]);
        centerX = (x[0] + x[1]) / 2;
        centerY = (y[0] + y[1]) / 2;
        refresh();
    }

    /** Gambar dua kali ukuran aslinya, supaya tetap tajam. */
    public BufferedImage toImage() {
        BufferedImage image = new BufferedImage(getWidth() * 2, getHeight() * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.scale(2, 2);
        paint(g);
        g.dispose();
        return image;
    }

    public void zoomCenter(double factor) {
        zoom(factor, getWidth() / 2.0, getHeight() / 2.0);
    }

    /** Titik di bawah kursor tetap di tempatnya saat diperbesar. */
    private void zoom(double factor, double px, double py) {
        double x = toX(px);
        double y = toY(py);
        if (Math.max(scaleX, scaleY) * factor > 1e6 || Math.min(scaleX, scaleY) * factor < 0.01) return;
        scaleX *= factor;
        scaleY *= factor;
        centerX = limit(x - (px - getWidth() / 2.0) / scaleX);
        centerY = limit(y + (py - getHeight() / 2.0) / scaleY);
        refresh();
    }

    private void refresh() {
        if (getWidth() > 0) {
            for (Curve c : curves) c.roots = RootFinder.find(c.f, toX(0), toX(getWidth()));
        }
        onChange.run();
        repaint();
    }

    private static double limit(double v) {
        return Math.max(-1e6, Math.min(1e6, v));
    }

    // Dari piksel ke koordinat, dan sebaliknya. Sumbu y layar mengarah ke bawah, jadi dibalik.
    private double toX(double px) {
        return centerX + (px - getWidth() / 2.0) / scaleX;
    }

    private double toY(double py) {
        return centerY - (py - getHeight() / 2.0) / scaleY;
    }

    private double pixelX(double x) {
        return (x - centerX) * scaleX + getWidth() / 2.0;
    }

    private double pixelY(double y) {
        return getHeight() / 2.0 - (y - centerY) * scaleY;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        drawGrid(g);
        for (Curve c : curves) drawCurve(g, c);
        for (Curve c : curves) {
            for (double r : c.roots) drawDot(g, pixelX(r), pixelY(0), c.color);
        }
        drawTrace(g);
        g.dispose();
    }

    private void drawGrid(Graphics2D g) {
        double stepX = niceStep(80 / scaleX);
        double stepY = niceStep(60 / scaleY);
        int w = getWidth();
        int h = getHeight();
        double axisX = pixelX(0);
        double axisY = pixelY(0);
        FontMetrics fm = g.getFontMetrics();

        g.setColor(GRID);
        for (long i = (long) Math.ceil(toX(0) / stepX); i * stepX <= toX(w); i++) g.drawLine((int) pixelX(i * stepX), 0, (int) pixelX(i * stepX), h);
        for (long i = (long) Math.ceil(toY(h) / stepY); i * stepY <= toY(0); i++) g.drawLine(0, (int) pixelY(i * stepY), w, (int) pixelY(i * stepY));

        g.setColor(AXIS);
        g.setStroke(new BasicStroke(1.4f));
        if (axisX >= 0 && axisX <= w) g.drawLine((int) axisX, 0, (int) axisX, h);
        if (axisY >= 0 && axisY <= h) g.drawLine(0, (int) axisY, w, (int) axisY);

        // kalau sumbunya di luar layar, angkanya ditempel di pinggir
        g.setColor(LABEL);
        int textY = (int) Math.max(fm.getAscent() + 4, Math.min(h - 6, axisY + fm.getAscent() + 4));
        for (long i = (long) Math.ceil(toX(0) / stepX); i * stepX <= toX(w); i++) {
            String s = format(i * stepX);
            if (i != 0) g.drawString(s, (int) pixelX(i * stepX) - fm.stringWidth(s) / 2, textY);
        }
        for (long i = (long) Math.ceil(toY(h) / stepY); i * stepY <= toY(0); i++) {
            String s = format(i * stepY);
            int textX = (int) Math.max(4, Math.min(w - fm.stringWidth(s) - 4, axisX - fm.stringWidth(s) - 6));
            if (i != 0) g.drawString(s, textX, (int) pixelY(i * stepY) + fm.getAscent() / 2 - 1);
        }
    }

    /** Jarak garis yang enak dibaca: 1, 2, atau 5 dikali pangkat sepuluh. */
    static double niceStep(double minimum) {
        double base = Math.pow(10, Math.floor(Math.log10(minimum)));
        for (int m : new int[] {1, 2, 5}) if (base * m >= minimum) return base * m;
        return base * 10;
    }

    private void drawCurve(Graphics2D g, Curve c) {
        Path2D path = new Path2D.Double();
        boolean drawing = false;
        double lastX = 0;
        double lastY = 0;
        int h = getHeight();

        for (double px = 0; px <= getWidth(); px += 0.5) {
            double x = toX(px);
            double y = c.f.applyAsDouble(x);
            if (Double.isNaN(y) || Double.isInfinite(y)) {
                drawing = false;
                continue;
            }
            // dijepit sedikit di luar layar, supaya nilai yang sangat besar tetap bisa digambar
            double py = Math.max(-h, Math.min(2.0 * h, pixelY(y)));
            if (drawing && !(Math.abs(y - lastY) * scaleY > 40 && jumps(c.f, lastX, x, lastY, y))) path.lineTo(px, py);
            else path.moveTo(px, py);
            drawing = true;
            lastX = x;
            lastY = y;
        }
        g.setColor(c.color);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
    }

    /**
     * Apakah grafiknya putus di antara a dan b, misalnya di asimtot tan(x)?
     * Rentangnya dipersempit terus ke bagian yang paling curam. Kalau selisihnya tidak ikut mengecil, berarti putus.
     */
    static boolean jumps(DoubleUnaryOperator f, double a, double b, double fa, double fb) {
        double first = Math.abs(fb - fa);
        for (int i = 0; i < 25; i++) {
            double mid = (a + b) / 2;
            double fm = f.applyAsDouble(mid);
            if (Double.isNaN(fm) || Double.isInfinite(fm)) return true;
            if (Math.abs(fm - fa) > Math.abs(fb - fm)) {
                b = mid;
                fb = fm;
            } else {
                a = mid;
                fa = fm;
            }
        }
        return Math.abs(fb - fa) > first / 2;
    }

    private void drawDot(Graphics2D g, double px, double py, Color color) {
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(px - 5.5, py - 5.5, 11, 11));
        g.setColor(color);
        g.setStroke(new BasicStroke(2.6f));
        g.draw(new Ellipse2D.Double(px - 4.5, py - 4.5, 9, 9));
    }

    /** Titik di grafik yang paling dekat dengan kursor, lengkap dengan koordinatnya. */
    private void drawTrace(Graphics2D g) {
        if (mouse == null) return;
        Curve nearest = null;
        double best = 60;
        double x = toX(mouse.x);
        for (Curve c : curves) {
            double distance = Math.abs(pixelY(c.f.applyAsDouble(x)) - mouse.y);
            if (distance < best) {
                best = distance;
                nearest = c;
            }
        }
        if (nearest == null) return;

        // kalau kursornya di dekat akar, menempel ke akarnya
        for (double r : nearest.roots) if (Math.abs(pixelX(r) - mouse.x) < 6) x = r;
        double y = nearest.roots.contains(x) ? 0 : nearest.f.applyAsDouble(x);

        double px = pixelX(x);
        double py = pixelY(y);
        drawDot(g, px, py, nearest.color);
        String s = "(" + format(x) + ", " + format(y) + ")";
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(s) + 16;
        int left = (int) Math.max(4, Math.min(getWidth() - w - 4, px + 12));
        int top = (int) Math.max(4, Math.min(getHeight() - 28, py - 34));
        g.setColor(AXIS);
        g.fillRoundRect(left, top, w, 24, 10, 10);
        g.setColor(Color.WHITE);
        g.drawString(s, left + 8, top + 16);
    }

    /** Empat angka di belakang koma, atau lebih untuk angka yang sangat kecil. */
    static String format(double value) {
        if (Math.abs(value) < 1e-9) return "0";
        if (Math.abs(value) >= 1e7) return String.format(java.util.Locale.US, "%.3e", value);
        BigDecimal v = Math.abs(value) < 0.01
                ? BigDecimal.valueOf(value).round(new MathContext(3))
                : BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP);
        return v.stripTrailingZeros().toPlainString();
    }
}
