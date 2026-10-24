import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Analyses a debt {@link Graph}: calculates net balances and proposes a
 * settlement that uses a greedy algorithm.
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
 * <p>Greedy settlement: repeatedly match the participant who owes the most with
 * the participant who is owed the most, and transfer the smaller of the two amounts.
 * Each step settles at least one participant completely. The result is always a
 * valid settlement, but it is not guaranteed to use the smallest possible number
 * of payments for every input.</p>
 *
 * <p>Tie-breaking rule: if several participants have the same balance, the one
 * who was added to the graph first is chosen. This makes the output deterministic.</p>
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

    /**
     * Proposes a settlement using the greedy algorithm.
     *
     * <p>The graph is never changed. The algorithm works on a private copy of
     * the net balances. Every returned payment has a positive amount. After
     * all payments are applied, every participant's balance is zero.
     * An empty graph, or a graph where all balances are zero, gives an empty list.</p>
     *
     * @return read-only list of payments, in the order they are proposed
     * @throws IllegalStateException if a total would overflow a long, or if an
     *         internal consistency check fails
     */
    public List<Settlement> minimizeCashFlow() {
        // Working copy: the real graph is never touched.
        Map<String, Long> working = new LinkedHashMap<>(calculateNetBalances());
        List<Settlement> settlements = new ArrayList<>();

        while (true) {
            String debtor = findLargestDebtor(working);
            if (debtor == null) {
                break; // nobody owes anything any more
            }
            String creditor = findLargestCreditor(working);
            if (creditor == null) {
                // Balances always sum to zero, so this should never happen.
                throw new IllegalStateException(
                        "Internal error: a debtor exists but no creditor was found.");
            }

            long debtorOwes = -working.get(debtor);      // positive number
            long creditorIsOwed = working.get(creditor); // positive number
            long amount = Math.min(debtorOwes, creditorIsOwed);

            settlements.add(new Settlement(debtor, creditor, amount));

            // The debtor moves up towards zero, the creditor moves down towards zero.
            working.put(debtor, working.get(debtor) + amount);
            working.put(creditor, working.get(creditor) - amount);
        }

        ensureAllZero(working);
        return Collections.unmodifiableList(settlements);
    }

    /**
     * Prints the proposed settlement to the console.
     *
     * @throws IllegalStateException if the settlement cannot be calculated
     */
    public void displaySettlements() {
        List<Settlement> settlements = minimizeCashFlow();

        System.out.println("Settlement Plan (greedy)");
        System.out.println("-".repeat(40));

        if (settlements.isEmpty()) {
            System.out.println("Nothing to settle. Every balance is already zero.");
            return;
        }

        int number = 1;
        for (Settlement settlement : settlements) {
            System.out.println("  " + number + ". " + settlement);
            number++;
        }
        System.out.println("-".repeat(40));
        System.out.println("Payments needed: " + settlements.size()
                + " (original debts: " + graph.getDebtCount() + ")");
    }

    // ----------------------------------------------------------------
    // Private helper methods
    // ----------------------------------------------------------------

    /**
     * Finds the participant with the most negative balance.
     * On a tie, the first participant in the map (added earliest) wins,
     * because only a strictly smaller balance replaces the current best.
     *
     * @return the name, or null if nobody has a negative balance
     */
    private static String findLargestDebtor(Map<String, Long> balances) {
        String best = null;
        long bestBalance = 0L;
        for (Map.Entry<String, Long> entry : balances.entrySet()) {
            if (entry.getValue() < bestBalance) {
                best = entry.getKey();
                bestBalance = entry.getValue();
            }
        }
        return best;
    }

    /**
     * Finds the participant with the most positive balance.
     * On a tie, the first participant in the map (added earliest) wins,
     * because only a strictly larger balance replaces the current best.
     *
     * @return the name, or null if nobody has a positive balance
     */
    private static String findLargestCreditor(Map<String, Long> balances) {
        String best = null;
        long bestBalance = 0L;
        for (Map.Entry<String, Long> entry : balances.entrySet()) {
            if (entry.getValue() > bestBalance) {
                best = entry.getKey();
                bestBalance = entry.getValue();
            }
        }
        return best;
    }

    /** Safety check: after settlement every working balance must be zero. */
    private static void ensureAllZero(Map<String, Long> balances) {
        for (Map.Entry<String, Long> entry : balances.entrySet()) {
            if (entry.getValue() != 0L) {
                throw new IllegalStateException(
                        "Internal error: balance of '" + entry.getKey()
                                + "' is " + entry.getValue() + " after settlement.");
            }
        }
    }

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