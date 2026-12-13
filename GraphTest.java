import java.util.List;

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

    private static void check(boolean ok, String message) {
        total++;
        if (!ok) {
            failed++;
            System.out.println("FAILED: " + message);
        }
    }
}
