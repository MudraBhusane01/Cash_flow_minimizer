import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Console menu for the Cash Flow Minimizer.
 *
 * <p>This class only handles input and output. All debt storage is done by
 * {@link Graph}, and all balance and settlement logic is done by
 * {@link CashFlowMinimizer}. No algorithm logic is repeated here.</p>
 *
 * <p>Amounts are whole currency units, and a single debt entered through the
 * menu may not exceed {@value #MAX_AMOUNT}. This keeps total balances far away
 * from the limits of the {@code long} type. Invalid menu choices, invalid
 * numbers and invalid names are reported with a message and never crash the
 * program.</p>
 */
public class Main {

    /** Largest single debt (in whole rupees) that the menu accepts. */
    private static final long MAX_AMOUNT = 1_000_000_000_000L;

    /** Thrown internally when the input stream ends (for example Ctrl+Z). */
    private static class EndOfInputException extends RuntimeException {
        EndOfInputException() {
            super("Input ended.");
        }
    }

    private final Scanner scanner;
    private Graph graph;
    private CashFlowMinimizer minimizer;

    /**
     * Creates the application with an empty graph.
     *
     * @param scanner the scanner used to read user input
     * @throws IllegalArgumentException if the scanner is null
     */
    public Main(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner must not be null.");
        }
        this.scanner = scanner;
        useGraph(new Graph());
    }

    /**
     * Program entry point. The Scanner is closed automatically at the end.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            new Main(scanner).run();
        }
    }

    /** Runs the menu loop until the user exits or the input ends. */
    public void run() {
        System.out.println("Welcome to the Cash Flow Minimizer (Graph + Greedy Algorithm)");
        boolean running = true;
        while (running) {
            try {
                printMenu();
                int choice = readMenuChoice();
                running = handleChoice(choice);
            } catch (EndOfInputException e) {
                System.out.println();
                System.out.println("Input ended. Exiting.");
                running = false;
            }
        }
    }

    // ----------------------------------------------------------------
    // Menu handling
    // ----------------------------------------------------------------

    /** Prints the main menu. */
    private void printMenu() {
        System.out.println();
        System.out.println("==============================");
        System.out.println("   CASH FLOW MINIMIZER");
        System.out.println("==============================");
        System.out.println("1. Add Participant");
        System.out.println("2. Add Debt");
        System.out.println("3. Display Graph");
        System.out.println("4. Display Net Balances");
        System.out.println("5. Minimize Cash Flow");
        System.out.println("6. Load Sample Data");
        System.out.println("7. Exit");
        System.out.println("------------------------------");
    }

    /**
     * Reads and checks the menu choice.
     *
     * @return the number typed, or -1 if the input was not a number
     *         (the error message has already been printed)
     */
    private int readMenuChoice() {
        String text = readLine("Enter your choice (1-7): ").trim();
        if (text.isEmpty()) {
            System.out.println("Invalid input: nothing was entered. Please enter a number from 1 to 7.");
            return -1;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            System.out.println("Invalid input: '" + text
                    + "' is not a number. Please enter a number from 1 to 7.");
            return -1;
        }
    }

    /**
     * Runs the action for the chosen menu number.
     *
     * @return false if the program should exit, true otherwise
     */
    private boolean handleChoice(int choice) {
        if (choice == -1) {
            return true; // error already reported
        }
        switch (choice) {
            case 1 -> addParticipant();
            case 2 -> addDebt();
            case 3 -> graph.displayGraph();
            case 4 -> showNetBalances();
            case 5 -> showSettlements();
            case 6 -> loadSampleData();
            case 7 -> {
                System.out.println("Goodbye!");
                return false;
            }
            default -> System.out.println("Invalid choice: " + choice
                    + ". Please enter a number from 1 to 7.");
        }
        return true;
    }

    // ----------------------------------------------------------------
    // Menu actions
    // ----------------------------------------------------------------

    /** Option 1: asks for a name and adds the participant. */
    private void addParticipant() {
        try {
            String name = readLine("Participant name: ");
            if (graph.addParticipant(name)) {
                System.out.println("Participant '" + name.trim() + "' added.");
            } else {
                System.out.println("Participant '" + name.trim()
                        + "' already exists. Nothing changed.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /** Option 2: asks for debtor, creditor and amount, then records the debt. */
    private void addDebt() {
        if (graph.getParticipantCount() < 2) {
            System.out.println("Add at least two participants first (menu option 1).");
            return;
        }
        System.out.println("Participants: " + String.join(", ", graph.getParticipants()));
        try {
            String debtor = readLine("Who owes the money (debtor)? ");
            String creditor = readLine("Who is owed the money (creditor)? ");
            long amount = parseAmount(readLine("Amount in whole rupees: "));

            graph.addDebt(debtor, creditor, amount);

            System.out.println("Recorded: " + debtor.trim() + " owes " + creditor.trim()
                    + " Rs. " + graph.getDebtAmount(debtor, creditor) + " in total.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /** Option 4: prints net balances, reporting any calculation error. */
    private void showNetBalances() {
        try {
            minimizer.displayNetBalances();
        } catch (IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /** Option 5: prints the proposed settlement, reporting any calculation error. */
    private void showSettlements() {
        try {
            minimizer.displaySettlements();
        } catch (IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /**
     * Option 6: replaces the current data with the project example.
     * A brand-new graph is built and swapped in, so loading the sample
     * twice never doubles the amounts. If data already exists, the user
     * must confirm first.
     */
    private void loadSampleData() {
        if (!graph.isEmpty()) {
            String answer = readLine(
                    "This will replace your current data. Continue? (yes/no): ")
                    .trim().toLowerCase();
            if (!answer.equals("yes") && !answer.equals("y")) {
                System.out.println("Cancelled. Your data was not changed.");
                return;
            }
        }

        Graph sample = new Graph();
        sample.addParticipant("A");
        sample.addParticipant("B");
        sample.addParticipant("C");
        sample.addDebt("A", "B", 500);
        sample.addDebt("B", "C", 300);
        sample.addDebt("C", "A", 200);

        useGraph(sample);
        System.out.println("Sample data loaded: A owes B Rs. 500, B owes C Rs. 300, C owes A Rs. 200.");
    }

    // ----------------------------------------------------------------
    // Helper methods
    // ----------------------------------------------------------------

    /** Makes the given graph current and creates a minimizer for it. */
    private void useGraph(Graph newGraph) {
        this.graph = newGraph;
        this.minimizer = new CashFlowMinimizer(newGraph);
    }

    /**
     * Prints a prompt and reads one full line.
     *
     * @throws EndOfInputException if there is no more input
     */
    private String readLine(String prompt) {
        System.out.print(prompt);
        try {
            return scanner.nextLine();
        } catch (NoSuchElementException e) {
            throw new EndOfInputException();
        }
    }

    /**
     * Converts text to a whole-number amount.
     *
     * <p>Zero and negative values are returned as they are, so that
     * {@link Graph#addDebt} can reject them with its own message.
     * Values above {@link #MAX_AMOUNT} are rejected here.</p>
     *
     * @throws IllegalArgumentException if the text is not a whole number,
     *         or if the amount is too large
     */
    private static long parseAmount(String text) {
        String trimmed = text.trim();
        long amount;
        try {
            amount = Long.parseLong(trimmed);
        } catch (NumberFormatException e) {
            if (trimmed.matches("[+-]?[0-9]+")) {
                // Digits only, so it IS a whole number, but too big for a long.
                if (trimmed.startsWith("-")) {
                    throw new IllegalArgumentException(
                            "Debt amount must be greater than zero, but was: '" + trimmed + "'.");
                }
                throw new IllegalArgumentException(tooLargeMessage(trimmed));
            }
            throw new IllegalArgumentException(
                    "Amount must be a whole number (digits only), but was: '" + trimmed + "'.");
        }
        if (amount > MAX_AMOUNT) {
            throw new IllegalArgumentException(tooLargeMessage(trimmed));
        }
        return amount;
    }

    /** Builds the message shown when an amount is above the allowed maximum. */
    private static String tooLargeMessage(String text) {
        return "Amount is too large. The maximum allowed amount is Rs. "
                + MAX_AMOUNT + ", but was: '" + text + "'.";
    }
}