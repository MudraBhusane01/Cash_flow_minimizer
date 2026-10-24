import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Calculates how much each participant owes or is owed in a debt {@link Graph}.
 *
 * <p>Definitions used by this class:</p>
 * <ul>
 *   <li>Total receivables: the sum of all debts that other people owe this participant.</li>
 *   <li>Total payables: the sum of all debts this participant owes to other people.</li>
 *   <li>Net balance = total receivables - total payables.</li>
 * </ul>
 *
 * <p>A negative net balance means the participant is a debtor (must pay).
 * A positive net balance means the participant is a creditor (will receive).
 * A zero net balance means the participant is already settled.</p>
 *
 * <p>This class only reads the graph. It never modifies it.
 * Balances are recalculated on every call, so they always match the current graph.
 * All amounts are whole currency units stored as {@code long}.</p>
 */
public class CashFlowMinimizer {

    /** The debt graph that is analysed. It is only read, never changed. */
    private final Graph graph;

    /**
     * Creates a minimizer for the given graph.
     *
     * @param graph the debt graph to analyse
     * @throws IllegalArgumentException if the graph is null
     */
    public CashFlowMinimizer(Graph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph must not be null.");
        }
        this.graph = graph;
    }

    /**
     * Calculates the total amount other people owe each participant.
     *
     * @return read-only map of participant name to total receivables,
     *         in the order participants were added to the graph
     * @throws IllegalStateException if a total would overflow a long
     */
    public Map<String, Long> calculateTotalReceivables() {
        Map<String, Long> receivables = createZeroMap();

        for (String debtor : graph.getParticipants()) {
            for (Map.Entry<String, Long> debt : graph.getDebts(debtor).entrySet()) {
                String creditor = debt.getKey();
                long newTotal = addSafely(receivables.get(creditor), debt.getValue(),
                        "receivables", creditor);
                receivables.put(creditor, newTotal);
            }
        }
        return Collections.unmodifiableMap(receivables);
    }

    /**
     * Calculates the total amount each participant owes to other people.
     *
     * @return read-only map of participant name to total payables,
     *         in the order participants were added to the graph
     * @throws IllegalStateException if a total would overflow a long
     */
    public Map<String, Long> calculateTotalPayables() {
        Map<String, Long> payables = createZeroMap();

        for (String debtor : graph.getParticipants()) {
            long total = 0L;
            for (long amount : graph.getDebts(debtor).values()) {
                total = addSafely(total, amount, "payables", debtor);
            }
            payables.put(debtor, total);
        }
        return Collections.unmodifiableMap(payables);
    }

    /**
     * Calculates the net balance of every participant.
     * Net balance = total receivables - total payables.
     * Negative = debtor, positive = creditor, zero = settled.
     *
     * @return read-only map of participant name to net balance,
     *         in the order participants were added; empty for an empty graph
     * @throws IllegalStateException if a total would overflow a long
     */
    public Map<String, Long> calculateNetBalances() {
        Map<String, Long> receivables = calculateTotalReceivables();
        Map<String, Long> payables = calculateTotalPayables();

        Map<String, Long> netBalances = new LinkedHashMap<>();
        for (String name : graph.getParticipants()) {
            // Both totals are between 0 and Long.MAX_VALUE, so this cannot overflow.
            netBalances.put(name, receivables.get(name) - payables.get(name));
        }
        return Collections.unmodifiableMap(netBalances);
    }

    /**
     * Returns the net balance of one participant.
     *
     * @param name the participant's name (trimmed before use)
     * @return the net balance of that participant
     * @throws IllegalArgumentException if the name is null, blank or unknown
     * @throws IllegalStateException if a total would overflow a long
     */
    public long getNetBalance(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Participant name must not be null or blank.");
        }
        String cleanName = name.trim();
        if (!graph.hasParticipant(cleanName)) {
            throw new IllegalArgumentException(
                    "Unknown participant: '" + cleanName + "'. Cannot calculate net balance.");
        }
        return calculateNetBalances().get(cleanName);
    }

    /**
     * Prints the net balance of every participant to the console.
     * Also prints the sum of all balances, which should always be 0.
     *
     * @throws IllegalStateException if a total would overflow a long
     */
    public void displayNetBalances() {
        Map<String, Long> balances = calculateNetBalances();

        System.out.println("Net Balances");
        System.out.println("-".repeat(40));

        if (balances.isEmpty()) {
            System.out.println("(no participants yet)");
            return;
        }

        long sum = 0L;
        for (Map.Entry<String, Long> entry : balances.entrySet()) {
            long balance = entry.getValue();
            sum += balance;
            System.out.println("  " + entry.getKey() + ": Rs. " + balance
                    + "  (" + describe(balance) + ")");
        }
        System.out.println("-".repeat(40));
        System.out.println("Sum of all balances: Rs. " + sum);
    }

    // ----------------------------------------------------------------
    // Private helper methods
    // ----------------------------------------------------------------

    /** Creates a map with every participant set to 0, in insertion order. */
    private Map<String, Long> createZeroMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (String name : graph.getParticipants()) {
            map.put(name, 0L);
        }
        return map;
    }

    /** Adds two amounts and fails clearly if the result does not fit in a long. */
    private static long addSafely(long current, long extra, String kind, String name) {
        try {
            return Math.addExact(current, extra);
        } catch (ArithmeticException e) {
            throw new IllegalStateException(
                    "Total " + kind + " for '" + name
                            + "' would exceed the maximum supported amount.");
        }
    }

    /** Turns a balance into a short human-readable status. */
    private static String describe(long balance) {
        if (balance < 0) {
            return "owes money";
        }
        if (balance > 0) {
            return "is owed money";
        }
        return "settled";
    }
}