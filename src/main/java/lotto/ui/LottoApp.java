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
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import lotto.domain.InvalidTicketException;
import lotto.domain.LottoMachine;
import lotto.domain.Milestone;
import lotto.domain.Simulation;
import lotto.domain.SimulationResult;
import lotto.domain.Ticket;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * JavaFX view only: reads the numbers, runs the {@link Simulation} and shows its result.
 *
 * <p>The simulation runs on a background thread, because the JavaFX Application Thread is the event loop
 * that draws the window: a long loop there freezes it, just like a blocking call on a Netty event loop.
 */
public class LottoApp extends Application {
    private static final String[] SET_NAMES = {"", "one number", "a set of two numbers",
            "a set of three numbers", "a set of four numbers", "a set of five numbers"};

    private final Simulation simulation = new Simulation(new LottoMachine(new SplittableRandom()));
    private final TextArea textArea = new TextArea();
    private final BooleanProperty running = new SimpleBooleanProperty(false);
    private final ObjectProperty<SimulationResult> lastResult = new SimpleObjectProperty<>();
    private Stage primaryStage;
    private Label counterLabel;
    private AtomicBoolean cancelRequested = new AtomicBoolean();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("Lotto simulator");
        primaryStage.setScene(initializeHomeScene());
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    @Override
    public void stop() {
        cancelRequested.set(true);   // the worker is a daemon thread anyway; this just ends it sooner
    }

    private Scene initializeHomeScene() {
        GridPane grid = new GridPane();
        grid.setPadding(new Insets(10));
        setAddFormToGrid(grid);
        setScoreToGrid(grid);
        return new Scene(grid, 250, 390);
    }

    private void refreshScene() {
        primaryStage.setScene(initializeHomeScene());
    }

    private void setAddFormToGrid(GridPane grid) {
        Label labelInformation = new Label("Input six numbers from 1 to 49: ");
        labelInformation.setPadding(new Insets(10));

        List<Integer> digits = IntStream.rangeClosed(Ticket.MIN, Ticket.MAX).boxed()
                .collect(Collectors.toCollection(ArrayList::new));
        Collections.shuffle(digits);

        List<Spinner<Integer>> spinners = new ArrayList<>();
        for (int i = 0; i < Ticket.PICK; i++) {
            Spinner<Integer> spinner = new Spinner<>();
            spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(Ticket.MIN, Ticket.MAX,
                    digits.get(i)));
            commitValuesFromKeyboard(spinner);
            spinner.disableProperty().bind(running);
            spinners.add(spinner);
        }

        Button runCheckRandomButton = createButton("Check your luck");
        runCheckRandomButton.setOnAction(e -> runSimulation(spinners));
        runCheckRandomButton.disableProperty().bind(running);

        Button runRandomDefaultValuesButton = createButton("Random new default values");
        runRandomDefaultValuesButton.setOnAction(e -> refreshScene());
        runRandomDefaultValuesButton.disableProperty().bind(running);

        Button showDetails = createButton("Show details");
        showDetails.setOnAction(e -> showDetailsWindow());
        showDetails.disableProperty().bind(running.or(lastResult.isNull()));

        Button cancel = createButton("Cancel");
        cancel.setOnAction(e -> cancelRequested.set(true));
        cancel.disableProperty().bind(running.not());

        int col = 1;
        int row = 1;
        grid.add(labelInformation, col, row++);
        for (Spinner<Integer> spinner : spinners) {
            grid.add(spinner, col, row++);
        }
        grid.add(runCheckRandomButton, col, row++);
        grid.add(runRandomDefaultValuesButton, col, row++);
        grid.add(showDetails, col, row++);
        grid.add(cancel, col, row);
    }

    private static Button createButton(String text) {
        Button button = new Button(text);
        button.setPrefSize(150, 30);
        button.setCursor(Cursor.HAND);
        return button;
    }

    private void runSimulation(List<Spinner<Integer>> spinners) {
        Ticket ticket;
        try {
            // a new ticket from the current spinner values on every click
            ticket = Ticket.of(spinners.stream().map(Spinner::getValue).toList());
        } catch (InvalidTicketException ex) {
            showInvalidTicketAlert(ex.getMessage());
            return;
        }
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
            running.set(false);
            counterLabel.textProperty().unbind();
            lastResult.set(task.getValue());
            appendToDetails(task.getValue());
            refreshScene();
        });
        task.setOnFailed(e -> {
            running.set(false);
            counterLabel.textProperty().unbind();
            refreshScene();
            showError(task.getException());
        });

        counterLabel.textProperty().bind(task.messageProperty());
        running.set(true);
        Thread worker = new Thread(task, "lotto-simulation");
        worker.setDaemon(true);   // does not keep the JVM alive when the window is closed
        worker.start();
    }

    private static String counterText(long attempts, Ticket ticket) {
        return "Counter of draws: " + NumberFormat.getIntegerInstance().format(attempts)
                + "\ntimes for values: " + ticket;
    }

    private static void showError(Throwable error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("The simulation failed");
        alert.setContentText(String.valueOf(error));
        alert.showAndWait();
    }

    private void showInvalidTicketAlert(String reason) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(reason);
        alert.setContentText("Enter six unique values!");
        alert.showAndWait();
    }

    private void appendToDetails(SimulationResult result) {
        StringBuilder text = new StringBuilder("\n---------------------\nResults for numbers: ")
                .append(result.ticket());
        if (result.cancelled()) {
            text.append(" (cancelled after ").append(returnFormatResults(result.attempts())).append(" draws)");
        }
        text.append('\n');
        for (Milestone milestone : result.milestones()) {
            text.append("Found ").append(milestone.hits()).append(" values. The values: ")
                    .append(milestone.numbers()).append(" hit after the ")
                    .append(returnFormatResults(milestone.attempt())).append(" attempt\n");
        }
        for (int hits = 1; hits < Ticket.PICK; hits++) {
            text.append("\nThe number of occurrences of hits for ").append(SET_NAMES[hits]).append(": ")
                    .append(returnFormatResults(result.drawsWithHits(hits)));
        }
        textArea.appendText(text.toString());
    }

    private void showDetailsWindow() {
        StackPane secondaryLayout = new StackPane(textArea);
        Stage newWindow = new Stage();
        newWindow.setTitle("Details");
        newWindow.setScene(new Scene(secondaryLayout, 450, 250));
        newWindow.initModality(Modality.WINDOW_MODAL);
        newWindow.initOwner(primaryStage);
        newWindow.show();
    }

    private void setScoreToGrid(GridPane grid) {
        SimulationResult result = lastResult.get();
        long attempts = result == null ? 0 : result.attempts();
        String numbers = result == null ? "[]" : result.ticket().toString();
        counterLabel = new Label("Counter of draws: " + returnFormatResults(attempts)
                + "\ntimes for values: " + numbers);
        counterLabel.setPadding(new Insets(10));
        grid.add(counterLabel, 1, 12);
    }

    private static String returnFormatResults(long counter) {
        NumberFormat formatter = NumberFormat.getInstance();
        if (counter % 1_000_000 == 0 && counter != 0) {
            return formatter.format(counter / 1_000_000) + "M";
        } else if (counter % 1000 == 0 && counter != 0) {
            return formatter.format(counter / 1000) + "K";
        }
        return formatter.format(counter);
    }

    private static boolean isNumericString(String input) {
        return input != null && !input.isEmpty() && input.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    private static <T> void commitEditorText(Spinner<T> spinner) {
        String text = spinner.getEditor().getText();
        SpinnerValueFactory<T> valueFactory = spinner.getValueFactory();
        if (!isNumericString(text) || valueFactory == null) {
            return;
        }
        StringConverter<T> converter = valueFactory.getConverter();
        if (converter != null) {
            valueFactory.setValue(converter.fromString(text));
        }
    }

    private static void commitValuesFromKeyboard(Spinner<Integer> numberInput) {
        numberInput.setEditable(true);
        numberInput.focusedProperty().addListener((s, ov, nv) -> {
            if (nv) return;
            commitEditorText(numberInput);
        });
    }
}
