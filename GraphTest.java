import java.util.List;
import java.util.function.DoubleUnaryOperator;

/** Tes sederhana tanpa pustaka tambahan. Jalankan: java GraphTest */
public class GraphTest {
    private static int failed = 0;
    private static int total = 0;

    public static void main(String[] args) {
        value("2+3*4", 0, 14);
        value("-x^2", 3, -9);
        value("2^3^2", 0, 512);
        value("2^-1", 0, 0.5);
        value("2x(x+1)", 3, 24);
        value("1/2x", 4, 2);
        value("xsin(x)", 2, 2 * Math.sin(2));
        value("y = sqrt(x) + ln(e)", 9, 4);
        value("2pi", 0, 2 * Math.PI);
        value("exp(1) - e", 0, 0);
        value("10 - 2 - 3", 0, 5);

        error("");
        error("2+");
        error("(x+1");
        error("x)");
        error("sin x");
        error("1.2.3");
        error("a+1");
        error("()");
        error(new String(new char[5000]).replace('\0', '('));
        error(new String(new char[5000]).replace('\0', '-') + "x");

        roots("x^3 - 4x", -2, 0, 2);
        roots("x^2", 0);
        roots("(x-1.2345)^2", 1.2345);
        roots("x^2 - 2x + 1", 1);
        roots("x^2 + 0.001");
        roots("1/x");
        roots("tan(x)", -3 * Math.PI, -2 * Math.PI, -Math.PI, 0, Math.PI, 2 * Math.PI, 3 * Math.PI);
        roots("sqrt(x-2)", 2);
        roots("sqrt(x) - 1", 1);
        roots("ln(x)", 1);
        roots("x^2/x");
        roots("sin(x)/x", -3 * Math.PI, -2 * Math.PI, -Math.PI, Math.PI, 2 * Math.PI, 3 * Math.PI);
        roots("abs(x-3)", 3);
        roots("0");
        roots("5");
        roots("1000000x - 1", 1e-6);

        intersections("x^2", "x + 6", -2, 3);
        intersections("x^3 - 4x", "2sin(x)", -2.179998, 0, 2.179998);
        intersections("x^2 + 1000", "2x + 999", 1);
        intersections("x^2", "x - 5");
        intersections("x", "x + 1");
        intersections("1/x", "x", -1, 1);
        intersections("1/x", "0");
        intersections("sqrt(x-2) + 1", "1", 2);
        intersections("abs(x)", "2", -2, 2);
        intersections("(x+1)^2", "x^2 + 2x + 1");

        same("(x+1)^2", "x^2 + 2x + 1", true);
        same("sqrt(x)", "x^0.5", true);
        same("x", "abs(x)", false);
        same("x", "x + 0.001", false);
        same("sqrt(-1)", "ln(-1)", false);

        describe("x^2", "x + 6", "Intersections: (-2, 4), (3, 9)");
        describe("x", "x + 1", "No intersections in this x range");
        describe("2x", "x + x", "Same graph in this x range");
        describe("sin(x)", "0", "Intersections: (-9.4248, 0), (-6.2832, 0), (-3.1416, 0) and 4 more");

        turningPoints("x^3 - 3x", "max", -1, "min", 1);
        turningPoints("x^2", "min", 0);
        turningPoints("-(x-1.2345)^2 + 4", "max", 1.2345);
        turningPoints("x^4", "min", 0);
        turningPoints("abs(x-3)", "min", 3);
        turningPoints("abs(x)^0.2", "min", 0);
        turningPoints("sin(x)", "min", -2.5 * Math.PI, "max", -1.5 * Math.PI, "min", -0.5 * Math.PI,
                "max", 0.5 * Math.PI, "min", 1.5 * Math.PI, "max", 2.5 * Math.PI);
        turningPoints("x^3");
        turningPoints("2x + 1");
        turningPoints("5");
        turningPoints("1/x");
        turningPoints("1/x^2");
        turningPoints("sqrt(x)");
        turningPoints("sin(x)^2 + cos(x)^2");
        turningPoints("(x+1)^2 - (x^2 + 2x + 1)");
        turningPoints("tan(x)");
        turningPoints("x + 1/x", "max", -1, "min", 1);
        // rentang yang salah satu titiknya jatuh hampir tepat di asimtot
        turningPointsIn("tan(x)", -2 * Math.PI, 2 * Math.PI);
        turningPointsIn("-tan(x)", -2 * Math.PI, 2 * Math.PI);
        turningPointsIn("1/(x-pi)", 0, 2 * Math.PI);
        turningPointsIn("1/cos(x)", -2 * Math.PI, 2 * Math.PI, "max", -Math.PI, "min", 0, "max", Math.PI);

        describeTurningPoints("x^3 - 3x", "Turning points: max (-1, 2), min (1, -2)");
        describeTurningPoints("x", "No turning points in view");
        describeTurningPoints("sin(3x)", "Turning points: max (-9.9484, 1), min (-8.9012, -1), max (-7.854, 1) and 17 more");

        System.out.println((total - failed) + " of " + total + " tests passed");
        if (failed > 0) System.exit(1);
    }

    private static void value(String text, double x, double expected) {
        double actual = Expression.parse(text).applyAsDouble(x);
        check(Math.abs(actual - expected) < 1e-9, text + " at " + x + " gave " + actual + ", expected " + expected);
    }

    private static void error(String text) {
        boolean rejected = false;
        try {
            Expression.parse(text);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        check(rejected, "\"" + (text.length() > 20 ? text.substring(0, 20) + "..." : text) + "\" should be rejected");
    }

    /** Mencari akar di antara -10 dan 10, lalu di rentang yang tidak simetris. */
    private static void roots(String text, double... expected) {
        for (double[] range : new double[][] {{-10, 10}, {-10.037, 9.871}}) {
            List<Double> found = RootFinder.find(Expression.parse(text), range[0], range[1]);
            boolean same = found.size() == expected.length;
            for (int i = 0; same && i < expected.length; i++) same = Math.abs(found.get(i) - expected[i]) < 1e-6;
            check(same, "roots of " + text + " gave " + found);
        }
    }

    /** Hasilnya harus sama kalau kedua fungsinya ditukar. */
    private static void intersections(String first, String second, double... expected) {
        DoubleUnaryOperator f = Expression.parse(first);
        DoubleUnaryOperator g = Expression.parse(second);
        for (double[] range : new double[][] {{-10, 10}, {-10.037, 9.871}}) {
            for (boolean swap : new boolean[] {false, true}) {
                List<Double> found = RootFinder.intersections(swap ? g : f, swap ? f : g, range[0], range[1]);
                boolean same = found.size() == expected.length;
                for (int i = 0; same && i < expected.length; i++) same = Math.abs(found.get(i) - expected[i]) < 1e-4;
                check(same, "intersections of " + first + " and " + second + " gave " + found);
            }
        }
    }

    private static void same(String first, String second, boolean expected) {
        boolean actual = RootFinder.same(Expression.parse(first), Expression.parse(second), -10, 10);
        check(actual == expected, first + " and " + second + " same graph: " + actual);
    }

    private static void describe(String first, String second, String expected) {
        String actual = RootFinder.describeIntersections(Expression.parse(first), Expression.parse(second), -10, 10);
        check(actual.equals(expected), first + " and " + second + " described as " + actual);
    }

    /** Pasangan jenis dan x, misalnya "max", -1, "min", 1. Diperiksa di dua rentang seperti akar. */
    private static void turningPoints(String text, Object... expected) {
        turningPointsIn(text, -10, 10, expected);
        turningPointsIn(text, -10.037, 9.871, expected);
    }

    private static void turningPointsIn(String text, double from, double to, Object... expected) {
        List<RootFinder.TurningPoint> found = RootFinder.turningPoints(Expression.parse(text), from, to);
        boolean same = found.size() * 2 == expected.length;
        for (int i = 0; same && i < found.size(); i++) {
            RootFinder.TurningPoint p = found.get(i);
            same = p.max == expected[2 * i].equals("max")
                    && Math.abs(p.x - ((Number) expected[2 * i + 1]).doubleValue()) < 1e-6;
        }
        StringBuilder s = new StringBuilder();
        for (RootFinder.TurningPoint p : found) s.append(p.max ? " max " : " min ").append(p.x);
        check(same, "turning points of " + text + " from " + from + " to " + to + " gave" + s);
    }

    private static void describeTurningPoints(String text, String expected) {
        String actual = RootFinder.describeTurningPoints(Expression.parse(text), -10, 10);
        check(actual.equals(expected), text + " turning points described as " + actual);
    }

    private static void check(boolean ok, String message) {
        total++;
        if (!ok) {
            failed++;
            System.out.println("FAILED: " + message);
        }
    }
}
