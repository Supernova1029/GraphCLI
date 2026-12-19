import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.DoubleUnaryOperator;
import javax.imageio.ImageIO;

/**
 * Kalkulator grafik untuk terminal.
 *   java GraphCLI "x^3 - 4x" --out graph.png   : sekali jalan
 *   java GraphCLI                              : mode interaktif
 */
public class GraphCLI {
    private static final String HELP = String.join(System.lineSeparator(),
            "GraphCLI, a graphing calculator for the terminal",
            "",
            "  java GraphCLI \"x^3 - 4x\" \"2sin(x)\"    draw up to four functions",
            "  java GraphCLI                         interactive mode",
            "",
            "  --x -5:5          range of x (default -10:10)",
            "  --y -2:2          range of y (default: same scale as x)",
            "  --out graph.png   save the graph as a PNG",
            "  --open            show the graph as an image",
            "  --window          open the window version",
            "  --color, --plain  force colours on or off");
    private static final String COMMANDS = String.join(System.lineSeparator(),
            "Type a function, for example x^3 - 4x, or a command:",
            "  range -5:5        set x            range -5:5 -2:2   set x and y",
            "  +  or  -          zoom in or out   left right up down  move the view",
            "  reset             starting view",
            "  save graph.png    save a PNG       open              show as an image",
            "  undo              remove the last  clear             remove all",
            "  help              this list        quit              leave");

    private final List<String> names = new ArrayList<>();
    private final List<DoubleUnaryOperator> functions = new ArrayList<>();
    private double[] x = {-10, 10};
    private double[] y = null; // null = mengikuti skala x
    private boolean color = System.console() != null && (System.getenv("WT_SESSION") != null || System.getenv("TERM") != null);

    public static void main(String[] args) {
        try {
            new GraphCLI().run(args);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(2);
        }
    }

    private void run(String[] args) throws IOException {
        String out = null;
        boolean open = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help":
                case "-h":
                    System.out.println(HELP);
                    return;
                case "--window":
                    GraphWindow.main(args);
                    return;
                case "--x":
                    x = range(next(args, ++i));
                    break;
                case "--y":
                    y = range(next(args, ++i));
                    break;
                case "--out":
                    out = next(args, ++i);
                    break;
                case "--open":
                    open = true;
                    break;
                case "--color":
                    color = true;
                    break;
                case "--plain":
                    color = false;
                    break;
                default:
                    if (args[i].startsWith("--")) throw new IllegalArgumentException("Unknown option " + args[i] + ". Try --help");
                    addFunction(args[i]);
            }
        }
        if (functions.isEmpty()) {
            if (out != null || open) throw new IllegalArgumentException("There is no function to draw");
            interactive();
            return;
        }
        show();
        if (out != null) save(out);
        if (open) openImage();
    }

    private void interactive() {
        System.out.println("GraphCLI, a graphing calculator for the terminal");
        System.out.println(COMMANDS);
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("> ");
            System.out.flush();
            if (!in.hasNextLine()) return;
            String line = in.nextLine().trim();
            if (line.equals("quit") || line.equals("exit")) return;
            try {
                command(line);
            } catch (IllegalArgumentException | IOException e) {
                System.out.println("Error: " + e.getMessage()); // salah ketik tidak boleh menutup program
            }
        }
    }

    private void command(String line) throws IOException {
        if (line.isEmpty()) return;
        String[] words = line.split("\\s+", 2);
        String rest = words.length > 1 ? words[1].trim() : "";
        switch (words[0]) {
            case "help":
                System.out.println(COMMANDS);
                return;
            case "save":
                if (rest.isEmpty()) throw new IllegalArgumentException("Give a file name: save graph.png");
                save(rest);
                return;
            case "open":
                openImage();
                return;
            case "clear":
                names.clear();
                functions.clear();
                System.out.println("All functions removed");
                return;
            case "undo":
                if (functions.isEmpty()) throw new IllegalArgumentException("There is nothing to remove");
                names.remove(names.size() - 1);
                functions.remove(functions.size() - 1);
                break;
            case "+":
                zoom(0.5);
                break;
            case "-":
                zoom(2);
                break;
            case "left":
                move(-0.25, 0);
                break;
            case "right":
                move(0.25, 0);
                break;
            case "up":
                move(0, 0.25);
                break;
            case "down":
                move(0, -0.25);
                break;
            case "reset":
                x = new double[] {-10, 10};
                y = null;
                break;
            case "range":
                String[] parts = rest.split("\\s+");
                double[] newX = range(parts[0]);
                y = parts.length > 1 ? range(parts[1]) : null;
                x = newX;
                break;
            default:
                addFunction(line);
        }
        show();
    }

    private void addFunction(String text) {
        if (functions.size() == GraphPanel.COLORS.length) throw new IllegalArgumentException("GraphCLI draws at most four functions");
        functions.add(Expression.parse(text));
        names.add(text);
    }

    private static String next(String[] args, int i) {
        if (i >= args.length) throw new IllegalArgumentException(args[i - 1] + " needs a value");
        return args[i];
    }

    /** "-5:5" menjadi {-5, 5}. Batasnya boleh berupa rumus, misalnya -2pi:2pi. */
    static double[] range(String text) {
        String[] parts = text.split(":");
        if (parts.length != 2) throw new IllegalArgumentException("Write a range like -5:5");
        double from = Expression.parse(parts[0]).applyAsDouble(Double.NaN);
        double to = Expression.parse(parts[1]).applyAsDouble(Double.NaN);
        double[] result = {from, to};
        if (!valid(result)) throw new IllegalArgumentException("A range goes from small to large, within -1000000:1000000");
        return result;
    }

    private static boolean valid(double[] r) {
        return r[1] - r[0] >= 1e-3 && Math.abs(r[0]) <= 1e6 && Math.abs(r[1]) <= 1e6;
    }

    /** Titik tengahnya tetap, lebar rentangnya yang berubah. Faktor 0.5 berarti dua kali lebih dekat. */
    private void zoom(double factor) {
        setView(scaled(x, factor), y == null ? null : scaled(y, factor));
    }

    private static double[] scaled(double[] r, double factor) {
        double middle = (r[0] + r[1]) / 2;
        double half = (r[1] - r[0]) / 2 * factor;
        return new double[] {middle - half, middle + half};
    }

    /** Bergeser sebagian dari lebar layar: 0.25 berarti seperempat layar. */
    private void move(double right, double up) {
        setView(shifted(x, right), up == 0 ? y : shifted(yRange(), up));
    }

    private static double[] shifted(double[] r, double part) {
        double distance = (r[1] - r[0]) * part;
        return new double[] {r[0] + distance, r[1] + distance};
    }

    private void setView(double[] newX, double[] newY) {
        if (!valid(newX) || (newY != null && !valid(newY))) throw new IllegalArgumentException("The view cannot go any further");
        x = newX;
        y = newY;
    }

    private double[] yRange() {
        if (y != null) return y;
        double half = (x[1] - x[0]) * TerminalGraph.ROWS * 2 / TerminalGraph.COLUMNS / 2;
        return new double[] {-half, half};
    }

    private void show() {
        double[] yNow = yRange();
        System.out.println(TerminalGraph.draw(functions, x, yNow, color));
        System.out.println("x " + text(x) + "   y " + text(yNow));
        for (int i = 0; i < functions.size(); i++) {
            String roots = RootFinder.describe(RootFinder.find(functions.get(i), x[0], x[1]));
            System.out.println(TerminalGraph.paint(i, "y" + (i + 1) + " = " + names.get(i), color) + "   " + roots);
            System.out.println("    " + RootFinder.describeTurningPoints(functions.get(i), x[0], x[1]));
        }
        for (int i = 0; i < functions.size(); i++) {
            for (int j = i + 1; j < functions.size(); j++) {
                System.out.println("y" + (i + 1) + " and y" + (j + 1) + "   "
                        + RootFinder.describeIntersections(functions.get(i), functions.get(j), x[0], x[1]));
            }
        }
    }

    private static String text(double[] range) {
        return GraphPanel.format(range[0]) + " to " + GraphPanel.format(range[1]);
    }

    private void save(String name) throws IOException {
        File file = new File(name.toLowerCase().endsWith(".png") ? name : name + ".png").getAbsoluteFile();
        if (!file.getParentFile().isDirectory()) throw new IOException("The folder " + file.getParent() + " does not exist");
        writeImage(file);
        System.out.println("Saved " + file);
    }

    private void openImage() throws IOException {
        if (!Desktop.isDesktopSupported()) throw new IOException("This system cannot open images. Use save instead");
        File file = File.createTempFile("graphcli-", ".png");
        writeImage(file);
        Desktop.getDesktop().open(file);
    }

    private void writeImage(File file) throws IOException {
        if (functions.isEmpty()) throw new IllegalArgumentException("There is no function to draw");
        List<GraphPanel.Curve> curves = new ArrayList<>();
        for (int i = 0; i < functions.size(); i++) curves.add(new GraphPanel.Curve(GraphPanel.COLORS[i], functions.get(i)));
        GraphPanel graph = new GraphPanel(() -> { });
        graph.setCurves(curves);
        graph.setView(1000, 600, x, yRange());
        ImageIO.write(graph.toImage(), "png", file);
    }
}