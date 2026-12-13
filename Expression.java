import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;

/**
 * Mengubah teks seperti "x^3 - 4x" menjadi fungsi yang bisa dihitung.
 *
 * Caranya "recursive descent": tiap tingkat prioritas punya satu method.
 *   sum     : + dan -
 *   product : * dan /, termasuk perkalian tanpa tanda seperti 2x
 *   unary   : tanda minus di depan
 *   power   : ^
 *   atom    : angka, x, pi, e, fungsi, atau isi kurung
 * Method yang prioritasnya rendah memanggil yang lebih tinggi, jadi urutan hitungnya otomatis benar.
 */
public class Expression {
    private static final int MAX_DEPTH = 100;
    private static final Map<String, DoubleUnaryOperator> FUNCTIONS = new LinkedHashMap<>();

    static {
        FUNCTIONS.put("sqrt", Math::sqrt);
        FUNCTIONS.put("cbrt", Math::cbrt);
        FUNCTIONS.put("asin", Math::asin);
        FUNCTIONS.put("acos", Math::acos);
        FUNCTIONS.put("atan", Math::atan);
        FUNCTIONS.put("sin", Math::sin);
        FUNCTIONS.put("cos", Math::cos);
        FUNCTIONS.put("tan", Math::tan);
        FUNCTIONS.put("abs", Math::abs);
        FUNCTIONS.put("exp", Math::exp);
        FUNCTIONS.put("log", Math::log10);
        FUNCTIONS.put("ln", Math::log);
    }

    private final String text;
    private int pos = 0;
    private int depth = 0;

    private Expression(String text) {
        this.text = text;
    }

    /** Pesan kesalahannya ditampilkan langsung ke pengguna. */
    public static DoubleUnaryOperator parse(String input) {
        String s = input.toLowerCase().replaceAll("\\s+", "")
                .replace('−', '-').replace('×', '*').replace("π", "pi");
        s = s.replaceFirst("^(y|f\\(x\\))=", "");
        if (s.isEmpty()) throw new IllegalArgumentException("Type a function of x");

        Expression parser = new Expression(s);
        DoubleUnaryOperator result = parser.sum();
        if (parser.pos < s.length()) throw parser.unexpected();
        return result;
    }

    private DoubleUnaryOperator sum() {
        DoubleUnaryOperator left = product();
        while (true) {
            DoubleUnaryOperator a = left;
            if (take('+')) {
                DoubleUnaryOperator b = product();
                left = x -> a.applyAsDouble(x) + b.applyAsDouble(x);
            } else if (take('-')) {
                DoubleUnaryOperator b = product();
                left = x -> a.applyAsDouble(x) - b.applyAsDouble(x);
            } else {
                return left;
            }
        }
    }

    private DoubleUnaryOperator product() {
        DoubleUnaryOperator left = unary();
        while (true) {
            DoubleUnaryOperator a = left;
            if (take('/')) {
                DoubleUnaryOperator b = unary();
                left = x -> a.applyAsDouble(x) / b.applyAsDouble(x);
            } else if (take('*') || startsAtom()) { // 2x dan 3(x+1) dibaca sebagai perkalian
                DoubleUnaryOperator b = unary();
                left = x -> a.applyAsDouble(x) * b.applyAsDouble(x);
            } else {
                return left;
            }
        }
    }

    private DoubleUnaryOperator unary() {
        enter();
        DoubleUnaryOperator result;
        if (take('-')) {
            DoubleUnaryOperator a = unary();
            result = x -> -a.applyAsDouble(x);
        } else if (take('+')) {
            result = unary();
        } else {
            result = power();
        }
        depth--;
        return result;
    }

    private DoubleUnaryOperator power() {
        DoubleUnaryOperator base = atom();
        if (!take('^')) return base;
        DoubleUnaryOperator exponent = unary(); // dari kanan: 2^3^2 = 2^(3^2)
        return x -> Math.pow(base.applyAsDouble(x), exponent.applyAsDouble(x));
    }

    private DoubleUnaryOperator atom() {
        if (take('(')) return closeBracket();
        if (pos < text.length() && isNumberPart(text.charAt(pos))) return number();

        for (Map.Entry<String, DoubleUnaryOperator> f : FUNCTIONS.entrySet()) {
            if (text.startsWith(f.getKey(), pos)) {
                pos += f.getKey().length();
                if (!take('(')) throw new IllegalArgumentException("Write " + f.getKey() + " with brackets: " + f.getKey() + "(x)");
                DoubleUnaryOperator outer = f.getValue();
                DoubleUnaryOperator inner = closeBracket();
                return x -> outer.applyAsDouble(inner.applyAsDouble(x));
            }
        }
        if (text.startsWith("pi", pos)) {
            pos += 2;
            return x -> Math.PI;
        }
        if (take('e')) return x -> Math.E;
        if (take('x')) return x -> x;
        throw unexpected();
    }

    /** Membaca isi kurung setelah "(" sudah dilewati. */
    private DoubleUnaryOperator closeBracket() {
        DoubleUnaryOperator inside = sum();
        if (!take(')')) {
            if (pos < text.length()) throw unexpected();
            throw new IllegalArgumentException("A closing bracket is missing");
        }
        return inside;
    }

    private DoubleUnaryOperator number() {
        int start = pos;
        while (pos < text.length() && isNumberPart(text.charAt(pos))) pos++;
        String digits = text.substring(start, pos);
        try {
            double value = Double.parseDouble(digits);
            return x -> value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + digits + "\" is not a number");
        }
    }

    private boolean startsAtom() {
        if (pos >= text.length()) return false;
        char c = text.charAt(pos);
        return c == '(' || isNumberPart(c) || (c >= 'a' && c <= 'z');
    }

    private static boolean isNumberPart(char c) {
        return (c >= '0' && c <= '9') || c == '.';
    }

    private boolean take(char c) {
        if (pos < text.length() && text.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void enter() {
        if (++depth > MAX_DEPTH) throw new IllegalArgumentException("This function is nested too deeply");
    }

    private IllegalArgumentException unexpected() {
        if (pos >= text.length()) return new IllegalArgumentException("The function is not finished");
        return new IllegalArgumentException("Unexpected \"" + text.charAt(pos) + "\"");
    }
}
