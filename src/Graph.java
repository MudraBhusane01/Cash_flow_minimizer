import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A directed, weighted graph that stores who owes money to whom.
 *
 * <p>Each participant is a vertex. Each debt is a directed edge from the
 * debtor to the creditor, and the edge weight is the amount owed.
 * The graph is stored as an adjacency list: every participant has a list
 * of the debts that start at that participant.</p>
 *
 * <p>Rules used by this class:</p>
 * <ul>
 *   <li>Participant names are trimmed and are case-sensitive.</li>
 *   <li>Adding a participant that already exists changes nothing.</li>
 *   <li>Adding a debt between the same debtor and creditor again
 *       combines it with the old debt by adding the amounts.</li>
 *   <li>Debts in opposite directions are kept as separate edges.</li>
 *   <li>Invalid input throws {@link IllegalArgumentException}.</li>
 *   <li>Amounts are whole currency units stored as {@code long}.</li>
 * </ul>
 */
public class Graph {

    /**
     * One directed edge of the graph.
     * The debtor is not stored here because it is the owner of the list
     * that contains this edge.
     */
    private static class DebtEdge {
        private final String creditor;
        private long amount;

        DebtEdge(String creditor, long amount) {
            this.creditor = creditor;
            this.amount = amount;
        }

        String getCreditor() {
            return creditor;
        }

        long getAmount() {
            return amount;
        }

        /** Adds to the amount. Throws ArithmeticException if long overflows. */
        void addAmount(long extra) {
            amount = Math.addExact(amount, extra);
        }
    }

    /** Adjacency list: participant name -> debts that this participant owes. */
    private final Map<String, List<DebtEdge>> adjacencyList = new LinkedHashMap<>();

    /** Number of distinct debt edges in the graph. */
    private int debtCount = 0;

    /**
     * Adds a new participant (vertex) to the graph.
     *
     * @param name the participant's name (trimmed before use)
     * @return true if the participant was added, false if already present
     * @throws IllegalArgumentException if the name is null or blank
     */
    public boolean addParticipant(String name) {
        String cleanName = requireValidName(name, "Participant");
        if (adjacencyList.containsKey(cleanName)) {
            return false;
        }
        adjacencyList.put(cleanName, new ArrayList<>());
        return true;
    }

    /**
     * Adds a debt (directed edge) from the debtor to the creditor.
     * If this debtor already owes this creditor, the amounts are added together.
     *
     * @param debtor   the participant who owes money
     * @param creditor the participant who is owed money
     * @param amount   the amount owed, must be greater than zero
     * @throws IllegalArgumentException if a name is null, blank or unknown,
     *         if debtor and creditor are the same, if the amount is zero or
     *         negative, or if combining amounts would overflow a long
     */
    public void addDebt(String debtor, String creditor, long amount) {
        String debtorName = requireExistingParticipant(debtor, "Debtor");
        String creditorName = requireExistingParticipant(creditor, "Creditor");

        if (debtorName.equals(creditorName)) {
            throw new IllegalArgumentException(
                    "A participant cannot owe money to themselves: '" + debtorName + "'.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Debt amount must be greater than zero, but was: " + amount);
        }

        List<DebtEdge> outgoingDebts = adjacencyList.get(debtorName);
        DebtEdge existingEdge = findEdge(outgoingDebts, creditorName);

        if (existingEdge == null) {
            outgoingDebts.add(new DebtEdge(creditorName, amount));
            debtCount++;
        } else {
            try {
                existingEdge.addAmount(amount);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException(
                        "Combined debt from '" + debtorName + "' to '" + creditorName
                                + "' would exceed the maximum supported amount.");
            }
        }
    }

    /**
     * Checks whether a participant exists. Never throws an exception:
     * null or blank names simply return false.
     *
     * @param name the name to look for
     * @return true if the participant exists
     */
    public boolean hasParticipant(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        return adjacencyList.containsKey(name.trim());
    }

    /**
     * Returns the participants in the order they were added.
     * The returned list is a read-only copy, so the graph cannot be
     * changed through it.
     *
     * @return unmodifiable list of participant names
     */
    public List<String> getParticipants() {
        return Collections.unmodifiableList(new ArrayList<>(adjacencyList.keySet()));
    }

    /**
     * Returns the debts owed by one participant as creditor -> amount.
     * The returned map is a read-only copy, in the order the debts were added.
     *
     * @param debtor the participant whose outgoing debts are wanted
     * @return unmodifiable map of creditor name to amount (empty if none)
     * @throws IllegalArgumentException if the name is null, blank or unknown
     */
    public Map<String, Long> getDebts(String debtor) {
        String debtorName = requireExistingParticipant(debtor, "Participant");
        Map<String, Long> copy = new LinkedHashMap<>();
        for (DebtEdge edge : adjacencyList.get(debtorName)) {
            copy.put(edge.getCreditor(), edge.getAmount());
        }
        return Collections.unmodifiableMap(copy);
    }

    /**
     * Returns how much the debtor directly owes the creditor.
     * Direction matters: the amount from A to B is not the amount from B to A.
     *
     * @param debtor   the participant who owes
     * @param creditor the participant who is owed
     * @return the amount, or 0 if there is no such debt
     * @throws IllegalArgumentException if a name is null, blank or unknown
     */
    public long getDebtAmount(String debtor, String creditor) {
        String debtorName = requireExistingParticipant(debtor, "Debtor");
        String creditorName = requireExistingParticipant(creditor, "Creditor");
        DebtEdge edge = findEdge(adjacencyList.get(debtorName), creditorName);
        return (edge == null) ? 0L : edge.getAmount();
    }

    /** @return the number of participants (vertices) */
    public int getParticipantCount() {
        return adjacencyList.size();
    }

    /** @return the number of distinct debt edges */
    public int getDebtCount() {
        return debtCount;
    }

    /** @return true if the graph has no participants */
    public boolean isEmpty() {
        return adjacencyList.isEmpty();
    }

    /**
     * Prints the graph to the console in adjacency-list form.
     * Each line shows one participant and everyone they owe.
     */
    public void displayGraph() {
        System.out.println("Debt Graph (" + getParticipantCount() + " participants, "
                + debtCount + " debts)");
        System.out.println("-".repeat(40));

        if (adjacencyList.isEmpty()) {
            System.out.println("(no participants yet)");
            return;
        }

        for (Map.Entry<String, List<DebtEdge>> entry : adjacencyList.entrySet()) {
            StringBuilder line = new StringBuilder();
            line.append("  ").append(entry.getKey()).append(" owes: ");

            List<DebtEdge> edges = entry.getValue();
            if (edges.isEmpty()) {
                line.append("nobody");
            } else {
                for (int i = 0; i < edges.size(); i++) {
                    if (i > 0) {
                        line.append(", ");
                    }
                    DebtEdge edge = edges.get(i);
                    line.append(edge.getCreditor())
                        .append(" (Rs. ").append(edge.getAmount()).append(")");
                }
            }
            System.out.println(line);
        }
    }

    // ----------------------------------------------------------------
    // Private helper methods
    // ----------------------------------------------------------------

    /** Rejects null or blank names and returns the trimmed name. */
    private static String requireValidName(String name, String role) {
        if (name == null) {
            throw new IllegalArgumentException(role + " name must not be null.");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException(role + " name must not be blank.");
        }
        return name.trim();
    }

    /** Validates the name, checks the participant exists, returns the trimmed name. */
    private String requireExistingParticipant(String name, String role) {
        String cleanName = requireValidName(name, role);
        if (!adjacencyList.containsKey(cleanName)) {
            throw new IllegalArgumentException(
                    "Unknown participant: '" + cleanName + "'. Add the participant first.");
        }
        return cleanName;
    }

    /** Looks through one adjacency list for the edge that goes to the creditor. */
    private static DebtEdge findEdge(List<DebtEdge> edges, String creditor) {
        for (DebtEdge edge : edges) {
            if (edge.getCreditor().equals(creditor)) {
                return edge;
            }
        }
        return null;
    }
}