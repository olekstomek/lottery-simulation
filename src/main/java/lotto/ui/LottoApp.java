package lotto.ui;

import javafx.application.Application;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import lotto.domain.InvalidTicketException;
import lotto.domain.LottoMachine;
import lotto.domain.Milestone;
import lotto.domain.Simulation;
import lotto.domain.SimulationResult;
import lotto.domain.Ticket;

import java.net.URL;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * JavaFX view only: reads the numbers, runs the {@link Simulation} and shows its result.
 *
 * <p>The window is built once. Buttons and spinners follow the {@code running} and {@code lastResult}
 * properties through bindings, so nothing has to be rebuilt after a run.
 *
 * <p>The simulation runs on a background thread, because the JavaFX Application Thread is the event loop
 * that draws the window: a long loop there freezes it, just like a blocking call on a Netty event loop.
 */
public class LottoApp extends Application {
    private static final System.Logger LOG = System.getLogger(LottoApp.class.getName());
    private static final int WIDTH = 300;
    private static final int FORM_HEIGHT = 400;
    private static final KeyCombination ABOUT_KEY = new KeyCodeCombination(KeyCode.F1);
    /** The window is in English, so numbers are too: 13,983,816 and 0.4, whatever the system locale. */
    static final Locale LOCALE = Locale.US;

    private final BooleanProperty running = new SimpleBooleanProperty(false);
    private final ObjectProperty<SimulationResult> lastResult = new SimpleObjectProperty<>();
    private final List<Spinner<Integer>> spinners = new ArrayList<>();
    private final Label counterLabel = new Label();
    private final TextArea details = new TextArea();
    private Stage primaryStage;
    private Stage detailsStage;
    private Image icon;
    private AtomicBoolean cancelRequested = new AtomicBoolean();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle(AppInfo.NAME);
        URL iconUrl = LottoApp.class.getResource(AppInfo.ICON);
        if (iconUrl != null) {   // a missing icon only costs the picture in the title bar and task bar
            icon = new Image(iconUrl.toExternalForm());
            primaryStage.getIcons().add(icon);
        }
        BorderPane root = new BorderPane(createForm());
        root.setTop(createMenuBar());
        // no fixed size: the scene adds the menu bar's height, which is 0 when macOS shows it in the screen's top bar
        primaryStage.setScene(new Scene(root));
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    @Override
    public void stop() {
        cancelRequested.set(true);   // the worker is a daemon thread anyway; this just ends it sooner
    }

    private MenuBar createMenuBar() {
        MenuItem reportProblem = new MenuItem("Report a problem...");
        reportProblem.setOnAction(e -> openInBrowser(AppInfo.ISSUES_URL));

        MenuItem about = new MenuItem("About " + AppInfo.NAME);
        about.setAccelerator(ABOUT_KEY);
        about.setOnAction(e -> showAboutDialog());

        MenuBar menuBar = new MenuBar(new Menu("Help", null, reportProblem, about));
        menuBar.setUseSystemMenuBar(true);   // on macOS the menu goes to the screen's top bar, as users expect
        return menuBar;
    }

    private GridPane createForm() {
        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10));
        grid.setPrefSize(WIDTH, FORM_HEIGHT);

        Label labelInformation = new Label("Input six numbers from 1 to 49:");
        labelInformation.setPadding(new Insets(10));

        List<Integer> defaults = randomNumbers();
        for (int i = 0; i < Ticket.PICK; i++) {
            Spinner<Integer> spinner = new Spinner<>(Ticket.MIN, Ticket.MAX, defaults.get(i));
            allowOnlyNumbersFromKeyboard(spinner);
            spinner.disableProperty().bind(running);
            spinners.add(spinner);
        }

        Button check = createButton("Check your luck");
        check.setDefaultButton(true);   // Enter starts the simulation
        check.setOnAction(e -> runSimulation());
        check.disableProperty().bind(running);

        Button random = createButton("Random new numbers");
        random.setOnAction(e -> fillSpinners(randomNumbers()));
        random.disableProperty().bind(running);

        Button showDetails = createButton("Show details");
        showDetails.setOnAction(e -> showDetailsWindow());
        showDetails.disableProperty().bind(running.or(lastResult.isNull()));

        Button cancel = createButton("Cancel");
        cancel.setCancelButton(true);   // Esc stops the simulation
        cancel.setOnAction(e -> cancelRequested.set(true));
        cancel.disableProperty().bind(running.not());

        counterLabel.setPadding(new Insets(10));
        counterLabel.setWrapText(true);
        counterLabel.setMaxWidth(WIDTH - 20);
        counterLabel.setText(counterText(0, null));

        int col = 1;
        int row = 1;
        grid.add(labelInformation, col, row++);
        for (Spinner<Integer> spinner : spinners) {
            grid.add(spinner, col, row++);
        }
        grid.add(check, col, row++);
        grid.add(random, col, row++);
        grid.add(showDetails, col, row++);
        grid.add(cancel, col, row++);
        grid.add(counterLabel, col, row);
        return grid;
    }

    private static Button createButton(String text) {
        Button button = new Button(text);
        button.setPrefSize(180, 30);
        button.setCursor(Cursor.HAND);
        return button;
    }

    private static List<Integer> randomNumbers() {
        List<Integer> numbers = IntStream.rangeClosed(Ticket.MIN, Ticket.MAX).boxed()
                .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(numbers);
        return numbers.subList(0, Ticket.PICK);
    }

    private void fillSpinners(List<Integer> numbers) {
        for (int i = 0; i < Ticket.PICK; i++) {
            spinners.get(i).getValueFactory().setValue(numbers.get(i));
        }
    }

    /**
     * The editor accepts at most two digits, so the text always parses. On focus loss the text is committed;
     * the value factory clamps it to 1-49, and an empty field gets its previous value back.
     */
    private static void allowOnlyNumbersFromKeyboard(Spinner<Integer> spinner) {
        SpinnerValueFactory<Integer> factory = spinner.getValueFactory();
        StringConverter<Integer> digits = factory.getConverter();
        factory.setConverter(new StringConverter<>() {
            @Override
            public String toString(Integer value) {
                return digits.toString(value);
            }

            @Override
            public Integer fromString(String text) {
                // the default converter turns "" into null, which would leave the spinner without a value
                return text == null || text.isBlank() ? factory.getValue() : digits.fromString(text);
            }
        });
        spinner.setEditable(true);
        spinner.getEditor().setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,2}") ? change : null));
        spinner.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                commitOrRestore(spinner);
            }
        });
    }

    private static void commitOrRestore(Spinner<Integer> spinner) {
        if (spinner.getEditor().getText().isEmpty()) {
            spinner.getEditor().setText(String.valueOf(spinner.getValue()));
        } else {
            spinner.commitValue();
        }
    }

    private void runSimulation() {
        spinners.forEach(LottoApp::commitOrRestore);   // a value typed but not committed yet, e.g. Enter pressed
        Ticket ticket;
        try {
            // a new ticket from the current spinner values on every click
            ticket = Ticket.of(spinners.stream().map(Spinner::getValue).toList());
        } catch (InvalidTicketException ex) {
            showInvalidTicketAlert(ex.getMessage());
            return;
        }
        // a new simulation per run: SplittableRandom is not thread-safe, so no two runs may share one
        Simulation simulation = new Simulation(new LottoMachine(new SplittableRandom()));
        AtomicBoolean cancelFlag = new AtomicBoolean();
        cancelRequested = cancelFlag;

        Task<SimulationResult> task = new Task<>() {
            @Override
            protected SimulationResult call() {
                updateMessage(counterText(0, ticket));
                // updateMessage may be called from any thread; JavaFX hands the latest value to the UI thread
                return simulation.runUntilJackpot(ticket,
                        attempts -> updateMessage(counterText(attempts, ticket)),
                        cancelFlag::get);
            }
        };
        task.setOnSucceeded(e -> {          // runs on the JavaFX Application Thread
            SimulationResult result = task.getValue();
            finishRun(counterText(result.attempts(), ticket));
            lastResult.set(result);
            details.appendText(DetailsFormatter.format(result));
            details.positionCaret(details.getLength());   // the details window may be open: show the new run
        });
        task.setOnFailed(e -> {
            finishRun(counterText(0, ticket));
            showError(task.getException());
        });

        counterLabel.textProperty().bind(task.messageProperty());
        running.set(true);
        Thread worker = new Thread(task, "lotto-simulation");
        worker.setDaemon(true);   // does not keep the JVM alive when the window is closed
        worker.start();
    }

    private void finishRun(String counterText) {
        counterLabel.textProperty().unbind();
        counterLabel.setText(counterText);
        running.set(false);
    }

    private static String counterText(long attempts, Ticket ticket) {
        return "Counter of draws: " + NumberFormat.getIntegerInstance(LOCALE).format(attempts)
                + "\nfor numbers: " + (ticket == null ? "[]" : ticket);
    }

    /** Owned by the main window, so the alert opens over it and not on another screen or behind it. */
    private Alert alert(Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.initOwner(primaryStage);
        return alert;
    }

    private void showInvalidTicketAlert(String reason) {
        Alert alert = alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(reason);
        alert.setContentText("Enter six unique values!");
        alert.showAndWait();
    }

    private void showError(Throwable error) {
        LOG.log(System.Logger.Level.ERROR, "The simulation failed", error);   // the alert shows no stack trace
        Alert alert = alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("The simulation failed");
        alert.setContentText(String.valueOf(error));
        alert.showAndWait();
    }

    /** Name, version, author and a link to the GitHub issues, where problems and ideas can be reported. */
    private void showAboutDialog() {
        Label description = new Label(AppInfo.DESCRIPTION);
        description.setWrapText(true);

        Hyperlink issues = new Hyperlink(AppInfo.ISSUES_URL);
        issues.setOnAction(e -> openInBrowser(AppInfo.ISSUES_URL));
        Hyperlink repository = new Hyperlink(AppInfo.REPOSITORY_URL);
        repository.setOnAction(e -> openInBrowser(AppInfo.REPOSITORY_URL));

        VBox content = new VBox(6,
                description,
                new Label("Author: " + AppInfo.AUTHOR + " · MIT License"),
                new Label("Source code:"), repository,
                new Label("Found a bug or have an idea? Report it on GitHub:"), issues);
        content.setPrefWidth(380);

        Alert alert = alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About");
        alert.setHeaderText(AppInfo.NAME + " " + AppInfo.version());
        alert.getDialogPane().setContent(content);
        alert.showAndWait();
    }

    /** Opens the page in the default browser; the HostServices of JavaFX need no java.awt.Desktop. */
    private void openInBrowser(String url) {
        getHostServices().showDocument(url);
    }

    /**
     * One details window for the whole session, created on first use. It does not block the main window,
     * so it can stay open next to it while new runs are added to the log.
     */
    private void showDetailsWindow() {
        if (detailsStage == null) {
            details.setEditable(false);
            details.setFont(Font.font("Monospaced", 12));   // keeps the statistics columns aligned
            detailsStage = new Stage();
            detailsStage.setTitle("Details");
            if (icon != null) {
                detailsStage.getIcons().add(icon);
            }
            Scene detailsScene = new Scene(new StackPane(details), 560, 320);
            // a menu accelerator only works in its own window, so F1 is added here too
            detailsScene.getAccelerators().put(ABOUT_KEY, this::showAboutDialog);
            detailsStage.setScene(detailsScene);
            detailsStage.initOwner(primaryStage);
        }
        detailsStage.show();
        detailsStage.toFront();
        details.positionCaret(details.getLength());   // scroll to the latest run
    }

    /** Text shown in the details window for one run. */
    static final class DetailsFormatter {

        static String format(SimulationResult result) {
            NumberFormat integers = NumberFormat.getIntegerInstance(LOCALE);
            NumberFormat decimals = NumberFormat.getNumberInstance(LOCALE);
            decimals.setMinimumFractionDigits(1);
            decimals.setMaximumFractionDigits(1);

            StringBuilder text = new StringBuilder("---------------------\nResults for numbers: ")
                    .append(result.ticket());
            if (result.cancelled()) {
                text.append(" (cancelled after ").append(integers.format(result.attempts())).append(" draws)");
            }
            text.append('\n');
            for (Milestone milestone : result.milestones()) {
                text.append("Found ").append(milestone.hits()).append(milestone.hits() == 1 ? " value " : " values ")
                        .append(milestone.numbers()).append(" in draw no. ")
                        .append(integers.format(milestone.attempt())).append('\n');
            }
            text.append("\nDraws by number of hits:\n")
                    .append(String.format(LOCALE, "%6s %15s %17s\n", "hits", "actual", "expected"));
            for (int hits = 0; hits <= Ticket.PICK; hits++) {
                text.append(String.format(LOCALE, "%6d %15s %17s\n", hits, integers.format(result.drawsWithHits(hits)),
                        decimals.format(result.expectedDrawsWithHits(hits))));
            }
            return text.append('\n').toString();
        }

        private DetailsFormatter() {
        }
    }
}
