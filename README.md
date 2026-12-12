# lottery-simulation
### It is a program that simulates the draw of 6 unique numbers in the range from **1 and 49** and compares them with the numbers you enter.
![lotto-simulator](lotto-simulator.png)
 
A program written using JavaFX without using FXML, graphically simple. 

### Download

Ready-made packages are on the [Releases](https://github.com/olekstomek/lottery-simulation/releases/latest) page. Each one carries its own Java runtime and JavaFX, so you do not need to install Java:

| System | File | How to start |
|---|---|---|
| Windows | `LottoSimulator-<version>-windows-x64.msi` | run the installer, then start _Lotto Simulator_ from the Start menu |
| Windows (no install) | `LottoSimulator-<version>-windows-x64.zip` | unpack, run `Lotto Simulator.exe` |
| macOS (Apple silicon / Intel) | `LottoSimulator-<version>-macos-arm64.dmg` / `-macos-x64.dmg` | open, drag the app to Applications |
| Debian, Ubuntu (24.04 or newer) | `lotto-simulator_<version>_amd64.deb` | `sudo apt install ./lotto-simulator_<version>_amd64.deb`, then start it from the menu or with `/opt/lotto-simulator/bin/lotto-simulator` |
| Other Linux | `lotto-simulator-<version>-linux-x64.tar.gz` | unpack, run `lotto-simulator/bin/lotto-simulator` |

The packages are not signed. On Windows, SmartScreen may warn: choose _More info_, then _Run anyway_. On macOS 15 (Sequoia) or newer, the first start is refused: close the message, open _System Settings → Privacy & Security_, scroll down to the note about _Lotto Simulator_, click _Open Anyway_ and confirm. Right-click → _Open_ no longer helps there; it still works on macOS 14 and older.

A release is built by the `release` workflow when a tag like `v1.0.0` is pushed; the tag has to match `version` in `build.gradle.kts`, which has to be plain numbers (`major.minor.patch`), because MSI and macOS packages take nothing else. `./gradlew printVersion` checks it.

### Build and run

You need any JDK 17 or newer to start Gradle. The build itself runs on JDK 25: Gradle uses an installed JDK 25 or downloads one. Gradle and JavaFX are downloaded by the wrapper too.

```
./gradlew run      # start the app
./gradlew test     # run the unit tests
```

`./gradlew installDist` puts a runnable copy in `build/install/lottery-simulation` (start it with `bin/lottery-simulation`), and `./gradlew distZip` packs the same into a zip. JavaFX ships native libraries per operating system, so build the zip on the system it should run on.

`./gradlew jpackage` builds a self-contained app for the current system in `build/jpackage/dist`; add `-PjpackageType=deb` (or `rpm`, `dmg`, `pkg`, `msi`, `exe`) for an installer. A `.deb` needs `fakeroot`, an `.msi` or `.exe` needs [WiX](https://wixtoolset.org/). The app icon is drawn by `src/packaging/icons/make_icons.py`, which writes it in the format of each system.

The code is split into `lotto.domain` (ticket, draws and the simulation, plain Java with unit tests) and `lotto.ui` (the JavaFX window).

* you can enter counts in boxes from the keyboard or using a spinner. 
* the boxes accept only digits (at most two); an empty box gets its previous value back. 
* giving the value to more than 49, the program will automatically set 49, giving a value less than 1 program set to 1. 
* you can use the random field settings with values (then you can also modify them). 
* you can not provide two of the same values in the draw, the program will display an information message with the message that you have provided duplicate values.

### What information do you get?

While the simulation runs, the counter of draws updates live and the _Cancel_ button (or Esc) stops it. The _Show details_ button opens the log of all runs. It becomes active after the first run, and the log window can stay open next to the main one while you start new runs. Numbers are always shown in US format (13,983,816), like the rest of the English interface.

For every run you see each draw that matched more of your numbers than any draw before it, up to the jackpot with all 6 (a level can be skipped: the first draw may already match 2 numbers), and how many draws matched exactly 0 to 6 numbers. Next to each count is the number expected in theory (the hypergeometric distribution: for example 6 hits have a chance of 1 in 13,983,816), so you can see that the random draws follow the odds:

```
---------------------
Results for numbers: [3, 10, 12, 33, 35, 45]
Found 2 values [3, 35] in draw no. 1
Found 3 values [10, 35, 45] in draw no. 117
Found 4 values [3, 12, 33, 35] in draw no. 337
Found 5 values [3, 12, 33, 35, 45] in draw no. 46,885
Found 6 values [3, 10, 12, 33, 35, 45] in draw no. 5,379,177

Draws by number of hits:
  hits          actual          expected
     0       2,346,263       2,345,132.8
     1       2,220,968       2,221,704.7
     2         711,701         712,084.8
     3          95,113          94,944.6
     4           5,038           5,210.4
     5              93              99.2
     6               1               0.4
```

On average the jackpot needs about 14 million draws, which takes well under a second.

### About and reporting problems

_Help → About Lotto simulator_ (or F1) shows the version, the author and links to the source code and to the issue tracker. _Help → Report a problem..._ opens the issue tracker in your browser.

![about-window](about-window.png)

Found a bug or have an idea? Please [open an issue on GitHub](https://github.com/olekstomek/lottery-simulation/issues).

The version is set once, in `build.gradle.kts`; Gradle writes it into the app when it builds.

Have fun!
