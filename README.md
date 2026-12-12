# lottery-simulation
### It is a program that simulates the draw of 6 unique numbers in the range from **1 and 49** and compares them with the numbers you enter.
![lotto-simulator](lotto-simulator.png)
 
A program written using JavaFX without using FXML, graphically simple. 

### Build and run

You need any JDK 17 or newer to start Gradle. The build itself runs on JDK 25: Gradle uses an installed JDK 25 or downloads one. Gradle and JavaFX are downloaded by the wrapper too.

```
./gradlew run      # start the app
./gradlew test     # run the unit tests
```

`./gradlew installDist` puts a runnable copy in `build/install/lottery-simulation` (start it with `bin/lottery-simulation`), and `./gradlew distZip` packs the same into a zip. JavaFX ships native libraries per operating system, so build the zip on the system it should run on.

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
