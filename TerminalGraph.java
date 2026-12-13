import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Menggambar grafik dengan huruf.
 * Satu huruf di terminal tingginya dua kali lebarnya, jadi tiap huruf dibagi dua (atas dan bawah)
 * memakai karakter setengah blok. Hasilnya titik-titik yang hampir persegi.
 */
public class TerminalGraph {
    public static final int COLUMNS = 80;
    public static final int ROWS = 24;
    private static final int SAMPLES = 8; // per kolom, supaya garis curam tidak bolong
    private static final int[] ANSI = {94, 91, 92, 93};

    public static String draw(List<DoubleUnaryOperator> functions, double[] xRange, double[] yRange, boolean color) {
        int dots = ROWS * 2;
        int[][] owner = new int[dots][COLUMNS]; // 0 = kosong, 1 = y1, 2 = y2, ...
        for (int i = 0; i < functions.size(); i++) plot(owner, i + 1, functions.get(i), xRange, yRange);

        int axisColumn = (int) Math.floor((0 - xRange[0]) / (xRange[1] - xRange[0]) * COLUMNS);
        int axisRow = (int) Math.floor(yRange[1] / (yRange[1] - yRange[0]) * dots / 2);
        StringBuilder out = new StringBuilder();
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int top = owner[row * 2][col];
                int bottom = owner[row * 2 + 1][col];
                if (top == 0 && bottom == 0) {
                    boolean vertical = col == axisColumn;
                    boolean horizontal = row == axisRow;
                    out.append(vertical && horizontal ? '+' : vertical ? '|' : horizontal ? '-' : ' ');
                } else {
                    out.append(block(top, bottom, color));
                }
            }
            out.append(System.lineSeparator());
        }
        return out.toString();
    }

    /** Teks berwarna sesuai nomor fungsinya. */
    public static String paint(int index, String text, boolean color) {
        return color ? "\u001b[" + ANSI[index] + "m" + text + "\u001b[0m" : text;
    }

    private static String block(int top, int bottom, boolean color) {
        if (top == bottom) return paint(top - 1, "\u2588", color);
        if (bottom == 0) return paint(top - 1, "\u2580", color);
        if (top == 0) return paint(bottom - 1, "\u2584", color);
        // dua fungsi bertemu di satu huruf: warna huruf untuk atas, warna latar untuk bawah
        return color ? "\u001b[" + ANSI[top - 1] + ";" + (ANSI[bottom - 1] + 10) + "m\u2580\u001b[0m" : "\u2588";
    }

    private static void plot(int[][] owner, int id, DoubleUnaryOperator f, double[] xRange, double[] yRange) {
        int dots = owner.length;
        double perDot = (yRange[1] - yRange[0]) / dots;
        boolean drawing = false;
        double lastX = 0;
        double lastY = 0;
        for (int i = 0; i < COLUMNS * SAMPLES; i++) {
            double x = xRange[0] + (i + 0.5) / (COLUMNS * SAMPLES) * (xRange[1] - xRange[0]);
            double y = f.applyAsDouble(x);
            if (Double.isNaN(y) || Double.isInfinite(y)) {
                drawing = false;
                continue;
            }
            int here = dot(y, yRange[1], perDot, dots);
            int from = here;
            if (drawing && !(Math.abs(y - lastY) > perDot * 2 && GraphPanel.jumps(f, lastX, x, lastY, y))) {
                int last = dot(lastY, yRange[1], perDot, dots);
                from = last < here ? last + 1 : last > here ? last - 1 : here;
            }
            for (int d = Math.max(0, Math.min(from, here)); d <= Math.min(dots - 1, Math.max(from, here)); d++) owner[d][i / SAMPLES] = id;
            drawing = true;
            lastX = x;
            lastY = y;
        }
    }

    private static int dot(double y, double top, double perDot, int dots) {
        return (int) Math.max(-2, Math.min(dots + 1, Math.floor((top - y) / perDot)));
    }
}