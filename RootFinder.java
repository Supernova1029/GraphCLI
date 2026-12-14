import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Mencari akar (titik potong dengan sumbu x) secara numerik di satu rentang.
 *
 * Rentangnya dibagi menjadi banyak titik, lalu dicari tiga pola:
 *   1. tandanya berubah (+ ke -)      : akar biasa, dipersempit dengan metode bagi dua
 *   2. |f| mengecil lalu membesar lagi : mungkin akar ganda yang hanya menyentuh sumbu, seperti x^2
 *   3. fungsinya mulai terdefinisi     : mungkin akar di tepi, seperti sqrt(x)
 */
public class RootFinder {
    private static final int SAMPLES = 2000;

    public static List<Double> find(DoubleUnaryOperator f, double from, double to) {
        List<Double> roots = new ArrayList<>();
        double step = (to - from) / SAMPLES;
        double[] x = new double[SAMPLES + 1];
        double[] y = new double[SAMPLES + 1];
        for (int i = 0; i <= SAMPLES; i++) {
            x[i] = from + i * step;
            y[i] = f.applyAsDouble(x[i]);
        }

        for (int i = 0; i <= SAMPLES; i++) {
            boolean zeroBefore = i > 0 && y[i - 1] == 0;
            boolean zeroAfter = i < SAMPLES && y[i + 1] == 0;
            if (y[i] == 0) {
                // beberapa nol berturut-turut berarti grafiknya menempel di sumbu x, bukan memotongnya
                if (!zeroBefore && !zeroAfter) add(roots, x[i], step);
                continue;
            }
            if (i < SAMPLES && y[i + 1] != 0) {
                boolean here = isFinite(y[i]);
                boolean next = isFinite(y[i + 1]);
                if (here && next && y[i] * Math.signum(y[i + 1]) < 0) {
                    double r = bisect(f, x[i], x[i + 1], y[i]);
                    // di asimtot seperti 1/x tandanya juga berubah, tapi nilainya tidak menuju nol
                    if (nearZero(f, r, Math.abs(y[i]) + Math.abs(y[i + 1]), 1e-6)) add(roots, r, step);
                } else if (here != next) {
                    double r = here ? domainEdge(f, x[i], x[i + 1]) : domainEdge(f, x[i + 1], x[i]);
                    if (nearZero(f, r, Math.abs(here ? y[i] : y[i + 1]), 1e-6)) add(roots, r, step);
                }
            }
            if (i > 0 && i < SAMPLES && touches(y[i - 1], y[i], y[i + 1])) {
                double r = lowest(f, x[i - 1], x[i + 1]);
                if (nearZero(f, r, Math.max(Math.abs(y[i - 1]), Math.abs(y[i + 1])), 1e-9)) add(roots, r, step);
            }
        }
        return roots;
    }

    /** Nilai x tempat dua grafik berpotongan, yaitu akar dari f(x) - g(x). */
    public static List<Double> intersections(DoubleUnaryOperator f, DoubleUnaryOperator g, double from, double to) {
        if (same(f, g, from, to)) return new ArrayList<>();
        return find(x -> difference(f.applyAsDouble(x), g.applyAsDouble(x)), from, to);
    }

    /** Apakah kedua grafiknya berimpit di seluruh rentang, seperti (x+1)^2 dan x^2 + 2x + 1? */
    public static boolean same(DoubleUnaryOperator f, DoubleUnaryOperator g, double from, double to) {
        boolean defined = false;
        for (int i = 0; i <= SAMPLES; i++) {
            double x = from + i * (to - from) / SAMPLES;
            double a = f.applyAsDouble(x);
            double b = g.applyAsDouble(x);
            if (isFinite(a) != isFinite(b)) return false;
            if (!isFinite(a)) continue;
            if (Math.abs(a - b) > 1e-12 * Math.max(1, Math.max(Math.abs(a), Math.abs(b)))) return false;
            defined = true;
        }
        return defined;
    }

    /** Selisih yang hanya berasal dari pembulatan double dianggap nol. */
    private static double difference(double a, double b) {
        double d = a - b;
        if (!isFinite(d)) return d; // di asimtot seperti 1/x tidak ada titik potong
        return Math.abs(d) <= 4 * Math.ulp(Math.max(Math.abs(a), Math.abs(b))) ? 0 : d;
    }

    /** Daftar titik potong dalam bentuk teks, misalnya "(-2, 4), (3, 9)". */
    public static String describeIntersections(DoubleUnaryOperator f, DoubleUnaryOperator g, double from, double to) {
        if (same(f, g, from, to)) return "Same graph in this x range";
        List<Double> points = intersections(f, g, from, to);
        if (points.isEmpty()) return "No intersections in this x range";
        int shown = points.size() > 6 ? 3 : points.size();
        StringBuilder s = new StringBuilder("Intersections: ");
        for (int i = 0; i < shown; i++) {
            double x = points.get(i);
            s.append(i > 0 ? ", " : "").append("(").append(GraphPanel.format(x)).append(", ")
                    .append(GraphPanel.format(f.applyAsDouble(x))).append(")");
        }
        if (points.size() > shown) s.append(" and ").append(points.size() - shown).append(" more");
        return s.toString();
    }

    /** Daftar akar dalam bentuk teks. Daftar yang panjang diringkas supaya muat. */
    public static String describe(List<Double> roots) {
        if (roots.isEmpty()) return "No roots in view";
        int shown = roots.size() > 6 ? 3 : roots.size();
        StringBuilder s = new StringBuilder("Roots in view: ");
        for (int i = 0; i < shown; i++) s.append(i > 0 ? ", " : "").append(GraphPanel.format(roots.get(i)));
        if (roots.size() > shown) s.append(" and ").append(roots.size() - shown).append(" more");
        return s.toString();
    }

    /** Metode bagi dua: rentangnya dipotong separuh terus, dan bagian yang tandanya berubah disimpan. */
    private static double bisect(DoubleUnaryOperator f, double a, double b, double fa) {
        for (int i = 0; i < 80; i++) {
            double mid = (a + b) / 2;
            double value = f.applyAsDouble(mid);
            if (value == 0) return mid;
            if ((value > 0) == (fa > 0)) a = mid;
            else b = mid;
        }
        return (a + b) / 2;
    }

    /** Titik terakhir tempat fungsinya masih punya nilai. */
    private static double domainEdge(DoubleUnaryOperator f, double good, double bad) {
        for (int i = 0; i < 80; i++) {
            double mid = (good + bad) / 2;
            if (isFinite(f.applyAsDouble(mid))) good = mid;
            else bad = mid;
        }
        return good;
    }

    /** Titik dengan |f| paling kecil, dicari dengan membuang sepertiga rentang di tiap langkah. */
    private static double lowest(DoubleUnaryOperator f, double a, double b) {
        for (int i = 0; i < 100; i++) {
            double left = a + (b - a) / 3;
            double right = b - (b - a) / 3;
            if (Math.abs(f.applyAsDouble(left)) < Math.abs(f.applyAsDouble(right))) b = right;
            else a = left;
        }
        return (a + b) / 2;
    }

    private static boolean touches(double before, double here, double after) {
        return isFinite(before) && isFinite(here) && isFinite(after)
                && (before > 0) == (here > 0) && (after > 0) == (here > 0)
                && Math.abs(here) <= Math.abs(before) && Math.abs(here) <= Math.abs(after)
                && !(here == before && here == after);
    }

    /** Nilainya harus jauh lebih kecil daripada di sekitarnya, dan titiknya bukan lubang seperti di x^2/x. */
    private static boolean nearZero(DoubleUnaryOperator f, double r, double around, double tolerance) {
        if (!(Math.abs(f.applyAsDouble(r)) <= around * tolerance)) return false;
        double tidy = Math.rint(r * 1e6) / 1e6;
        return Math.abs(tidy - r) > 1e-12 || isFinite(f.applyAsDouble(tidy));
    }

    private static void add(List<Double> roots, double r, double step) {
        if (roots.isEmpty() || r - roots.get(roots.size() - 1) > step * 0.01) roots.add(r);
    }

    private static boolean isFinite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }
}
