# GraphCLI

[![Tests](https://github.com/Supernova1029/GraphCLI/actions/workflows/tests.yml/badge.svg)](https://github.com/Supernova1029/GraphCLI/actions/workflows/tests.yml)

A graphing calculator for the terminal, written in plain Java. Type a function, see its graph right in the terminal, and save it as an image.

```
> java GraphCLI "x^3 - 4x" "2sin(x)" --x -5:5

                            █▀  █▄      |                 █
                           ▄▀    █▄     |                 █
                           █      █     |                ▄▀
                          █▀       █    |                █
▀▀▀▀▀█▄                   █        ▀▄   |       ▄█▀▀▀▀▀█▄█
      ▀█▄                ▄▀         █   |     ▄█▀       ▀█▄
        █▄               █          ▀█  |    ▄█          █▀█
         ▀█              █           █  |   █▀          ▄▀ ▀█
          ▀█            ▄▀            █ |  █▀           █    █
           ▀█           █             █ | █▀            █     █▄
            ▀█          █              █|█              █      █▄
             ▀█         █              ██               █       █▄
--------------▀█-------█---------------██--------------█---------█▄-------------
               ▀█      █              █ █              █          █▄
                ▀█     █            ▄█  |█             █           █▄
                  █    █           ▄█   |█            ▄▀            █▄
                   █▄ ▄▀          ▄█    | █           █              █▄
                    █▄█          █▀     | █▄          █               ▀█
                     ▀█▄       ▄█▀      |  █         ▄▀                ▀█▄
                      █▀█▄▄▄▄▄█▀        |  ▀▄        █                   ▀█▄▄▄▄▄
                      █                 |   █       ▄█
                     ▄▀                 |    █      █
                     █                  |    ▀█    ▄▀
                     █                  |     ▀█  ▄█

x -5 to 5   y -3 to 3
y1 = x^3 - 4x   Roots in view: -2, 0, 2
    Turning points: max (-1.1547, 3.0792), min (1.1547, -3.0792)
y2 = 2sin(x)   Roots in view: -3.1416, 0, 3.1416
    Turning points: max (-4.7124, 2), min (-1.5708, -2), max (1.5708, 2), min (4.7124, -2)
y1 and y2   Intersections: (-2.18, -1.6402), (0, 0), (2.18, 1.6402)
```

The same graph saved with `--out graph.png`:

![The graph as a PNG](graph.png)

## Features

- Draws up to four functions in the terminal, with colours where the terminal supports them
- Finds the roots in the visible range
- Finds the turning points (the highest and lowest points of each hump) in the visible range
- Finds where the graphs intersect
- Saves the graph as a PNG or opens it as an image
- Interactive mode: add functions, zoom with `+` and `-`, move with `left`, `right`, `up` and `down`
- Works in scripts: one command in, one image out
- No libraries needed

## Run it

You need a JDK, version 8 or newer ([Adoptium](https://adoptium.net) has a free one). Check it with `javac -version`.

```
git clone https://github.com/Supernova1029/GraphCLI.git
cd GraphCLI
javac -encoding UTF-8 *.java
java GraphCLI "x^2 - 4"
```

The `javac` line is only needed once. Put quotes around each function, and add options after it:

| Command | What it does |
|---|---|
| `java GraphCLI` | Starts interactive mode |
| `java GraphCLI "sin(x)" "cos(x)"` | Draws two functions together |
| `java GraphCLI "sin(x)" --x -2pi:2pi` | Picks the range of x |
| `java GraphCLI "x^3 - 4x" --out graph.png` | Saves the graph as an image |

All the options:

| Option | Meaning |
|---|---|
| `--x -5:5` | range of x, also accepts `-2pi:2pi` |
| `--y -2:2` | range of y |
| `--out graph.png` | save as a PNG, replacing a file with the same name |
| `--open` | show the graph as an image |
| `--window` | open the window version, with dragging and zooming |
| `--color`, `--plain` | force colours on or off |

Without a function, GraphCLI starts in interactive mode. Type `help` there to see the commands.
Run the tests with `java GraphTest`.

## What you can type

| | |
|---|---|
| Operators | `+ - * / ^` and brackets |
| Short multiplication | `2x`, `3(x+1)`, `xsin(x)` |
| Functions | `sin cos tan asin acos atan sqrt cbrt abs exp ln log` |
| Constants | `pi`, `e` |

`log` is base 10 and angles are in radians. Multiplication and division go from left to right, so `1/2x` means `(1/2)x`.

## How it works

- **`Expression`** reads the text with a recursive descent parser. Each priority level has its own method, so `2+3*4` is calculated in the right order.
- **`RootFinder`** samples the visible range at 2,001 points. Where the sign changes, it narrows the gap with bisection. It also checks for curves that only touch the axis, such as `x^2`, and skips false crossings, such as the one in `1/x`. Intersections of `f` and `g` are the roots of `f(x) - g(x)`. Turning points are found the same way: a sample higher or lower than both of its neighbours is narrowed down by cutting the gap into thirds, and peaks that keep growing, like the ones at the gaps in `tan(x)`, are skipped.
- **`TerminalGraph`** splits each character into an upper and a lower half, which doubles the vertical resolution.
- **`GraphPanel`** draws the image and the window version, and leaves a gap where a curve breaks, such as in `tan(x)`.

## Limits

The search for roots and intersections is numerical. Two of them that are very close together can be missed until you use a smaller range, and only real roots are shown. Turning points that are extremely flat, such as the one in `x^6`, can also be missed. Intersections are listed for the whole x range, even when their y value is above or below the view.
## License

MIT, see [LICENSE](LICENSE).
