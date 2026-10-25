// package Cash_flow_minimizer.test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Automated tests for Graph, CashFlowMinimizer and Settlement.
 *
 * <p>This is a plain Java test program (no JUnit, no Maven, no Gradle).
 * Each test is a static method. A test fails by throwing an AssertionError.
 * The program prints PASS, FAIL or ERROR for every test and exits with
 * code 1 if anything failed.</p>
 *
 * <p>Compile from the project root:
 * {@code javac -d out src\*.java test\CashFlowMinimizerTest.java}<br>
 * Run:
 * {@code java -cp out CashFlowMinimizerTest}</p>
 */
public class CashFlowMinimizerTest {

    /** One test case. It may throw any exception. */
    private interface TestCase {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== Cash Flow Minimizer automated tests ===");
        System.out.println();

        runTest("1. Empty graph", CashFlowMinimizerTest::testEmptyGraph);
        runTest("2. Single participant", CashFlowMinimizerTest::testSingleParticipant);
        runTest("3. One debt between two participants", CashFlowMinimizerTest::testOneDebt);
        runTest("4. Circular debts among three participants", CashFlowMinimizerTest::testCircularDebts);
        runTest("5. Multiple participants with overlapping debts", CashFlowMinimizerTest::testOverlappingDebts);
        runTest("6. Participant with zero net balance", CashFlowMinimizerTest::testZeroNetBalance);
        runTest("7. Duplicate debts are combined", CashFlowMinimizerTest::testDuplicateDebts);
        runTest("8. Invalid debt amounts are rejected", CashFlowMinimizerTest::testInvalidAmounts);
        runTest("9. Unknown and invalid participants are rejected", CashFlowMinimizerTest::testUnknownParticipants);
        runTest("10. Disconnected participant groups", CashFlowMinimizerTest::testDisconnectedGroups);
        runTest("11. Deterministic and read-only results", CashFlowMinimizerTest::testDeterministicAndReadOnly);
        runTest("12. Greedy is valid but not always minimum", CashFlowMinimizerTest::testGreedyLimitation);

        System.out.println();
        System.out.println("=== Result ===");
        System.out.println("Passed: " + passed + "   Failed: " + failed);

        if (failed > 0) {
            System.exit(1);
        }
    }

    // ----------------------------------------------------------------
    // Tests
    // ----------------------------------------------------------------

    private static void testEmptyGraph() {
        Graph graph = new Graph();
        List<Settlement> settlements = verifySettlement(graph, Map.of());
        assertTrue(settlements.isEmpty(), "empty graph needs no payments");
        assertTrue(graph.isEmpty(), "graph is still empty");
    }

    private static void testSingleParticipant() {
        Graph graph = graphWith("Solo");
        List<Settlement> settlements = verifySettlement(graph, Map.of("Solo", 0L));
        assertTrue(settlements.isEmpty(), "single participant needs no payments");
        assertEquals(0L, new CashFlowMinimizer(graph).getNetBalance("Solo"), "Solo balance");
    }

    private static void testOneDebt() {
        Graph graph = graphWith("A", "B");
        graph.addDebt("A", "B", 100);

        List<Settlement> settlements = verifySettlement(graph, Map.of("A", -100L, "B", 100L));
        assertEquals(List.of("A pays B Rs. 100"), asText(settlements), "payments");
    }

    private static void testCircularDebts() {
        Graph graph = graphWith("A", "B", "C");
        graph.addDebt("A", "B", 500);
        graph.addDebt("B", "C", 300);
        graph.addDebt("C", "A", 200);

        List<Settlement> settlements =
                verifySettlement(graph, Map.of("A", -300L, "B", 200L, "C", 100L));
        assertEquals(List.of("A pays B Rs. 200", "A pays C Rs. 100"),
                asText(settlements), "payments for the project example");

        // Equal circular debts cancel out completely.
        Graph equalCircle = graphWith("A", "B", "C");
        equalCircle.addDebt("A", "B", 100);
        equalCircle.addDebt("B", "C", 100);
        equalCircle.addDebt("C", "A", 100);
        List<Settlement> none =
                verifySettlement(equalCircle, Map.of("A", 0L, "B", 0L, "C", 0L));
        assertTrue(none.isEmpty(), "equal circular debts need no payments");
    }

    private static void testOverlappingDebts() {
        Graph graph = graphWith("A", "B", "C", "D");
        graph.addDebt("A", "B", 100);
        graph.addDebt("A", "C", 50);
        graph.addDebt("B", "C", 70);
        graph.addDebt("C", "D", 20);
        graph.addDebt("D", "A", 30);

        List<Settlement> settlements = verifySettlement(graph,
                Map.of("A", -120L, "B", 30L, "C", 100L, "D", -10L));
        assertEquals(List.of("A pays C Rs. 100", "A pays B Rs. 20", "D pays B Rs. 10"),
                asText(settlements), "payments");
    }

    private static void testZeroNetBalance() {
        Graph graph = graphWith("A", "B", "C");
        graph.addDebt("A", "B", 100);
        graph.addDebt("B", "C", 100);

        List<Settlement> settlements =
                verifySettlement(graph, Map.of("A", -100L, "B", 0L, "C", 100L));
        assertEquals(List.of("A pays C Rs. 100"), asText(settlements), "payments");
        for (Settlement s : settlements) {
            assertTrue(!s.getPayer().equals("B") && !s.getReceiver().equals("B"),
                    "B must not take part in any payment");
        }
    }

    private static void testDuplicateDebts() {
        Graph graph = graphWith("A", "B");
        graph.addDebt("A", "B", 100);
        graph.addDebt("A", "B", 50);

        assertEquals(150L, graph.getDebtAmount("A", "B"), "combined amount");
        assertEquals(1, graph.getDebtCount(), "only one edge after combining");

        List<Settlement> settlements =
                verifySettlement(graph, Map.of("A", -150L, "B", 150L));
        assertEquals(List.of("A pays B Rs. 150"), asText(settlements), "payments");

        // A debt in the opposite direction is a separate edge.
        graph.addDebt("B", "A", 30);
        assertEquals(2, graph.getDebtCount(), "opposite direction is a separate edge");
        verifySettlement(graph, Map.of("A", -120L, "B", 120L));
    }

    private static void testInvalidAmounts() {
        Graph graph = graphWith("A", "B");
        graph.addDebt("A", "B", 10);
        String before = snapshot(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.addDebt("A", "B", 0), "zero amount");
        assertThrows(IllegalArgumentException.class, () -> graph.addDebt("A", "B", -1), "negative amount");
        assertThrows(IllegalArgumentException.class,
                () -> graph.addDebt("A", "B", Long.MIN_VALUE), "most negative amount");
        assertThrows(IllegalArgumentException.class, () -> graph.addDebt("A", "A", 5), "self-debt");
        assertEquals(before, snapshot(graph), "graph unchanged after rejected amounts");

        // Settlement objects reject invalid amounts too.
        assertThrows(IllegalArgumentException.class, () -> new Settlement("A", "B", 0), "settlement zero");
        assertThrows(IllegalArgumentException.class, () -> new Settlement("A", "B", -5), "settlement negative");

        // Combining two huge debts would overflow a long and must be rejected.
        Graph big = graphWith("X", "Y");
        big.addDebt("X", "Y", Long.MAX_VALUE);
        assertThrows(IllegalArgumentException.class, () -> big.addDebt("X", "Y", 1), "overflow");
        assertEquals(Long.MAX_VALUE, big.getDebtAmount("X", "Y"), "amount unchanged after overflow");
    }

    private static void testUnknownParticipants() {
        Graph graph = graphWith("A", "B");
        graph.addDebt("A", "B", 10);
        CashFlowMinimizer minimizer = new CashFlowMinimizer(graph);
        String before = snapshot(graph);

        assertThrows(IllegalArgumentException.class, () -> graph.addDebt("Z", "B", 5), "unknown debtor");
        assertThrows(IllegalArgumentException.class, () -> graph.addDebt("A", "Z", 5), "unknown creditor");
        assertThrows(IllegalArgumentException.class, () -> graph.getDebts("Z"), "getDebts unknown");
        assertThrows(IllegalArgumentException.class, () -> graph.getDebtAmount("A", "Z"), "getDebtAmount unknown");
        assertThrows(IllegalArgumentException.class, () -> minimizer.getNetBalance("Z"), "getNetBalance unknown");

        assertThrows(IllegalArgumentException.class, () -> graph.addParticipant(null), "null participant");
        assertThrows(IllegalArgumentException.class, () -> graph.addParticipant("   "), "blank participant");
        assertThrows(IllegalArgumentException.class, () -> graph.addDebt(null, "B", 5), "null debtor");
        assertThrows(IllegalArgumentException.class, () -> graph.addDebt("A", "  ", 5), "blank creditor");
        assertThrows(IllegalArgumentException.class, () -> minimizer.getNetBalance(null), "null balance name");
        assertThrows(IllegalArgumentException.class, () -> new CashFlowMinimizer(null), "null graph");

        assertTrue(!graph.hasParticipant("Z"), "hasParticipant is false for unknown");
        assertTrue(!graph.hasParticipant(null), "hasParticipant is false for null");
        assertEquals(before, snapshot(graph), "graph unchanged after rejected input");
    }

    private static void testDisconnectedGroups() {
        Graph graph = graphWith("A", "B", "C", "D");
        graph.addDebt("A", "B", 50);
        graph.addDebt("C", "D", 70);

        List<Settlement> settlements = verifySettlement(graph,
                Map.of("A", -50L, "B", 50L, "C", -70L, "D", 70L));
        assertEquals(List.of("C pays D Rs. 70", "A pays B Rs. 50"),
                asText(settlements), "payments");
    }

    private static void testDeterministicAndReadOnly() {
        Graph graph = graphWith("A", "B", "C");
        graph.addDebt("A", "B", 500);
        graph.addDebt("B", "C", 300);
        graph.addDebt("C", "A", 200);
        CashFlowMinimizer minimizer = new CashFlowMinimizer(graph);

        assertEquals(minimizer.minimizeCashFlow(), minimizer.minimizeCashFlow(),
                "two runs give the same result");

        // Tie-break: equal balances, the participant added first is chosen first.
        Graph tie = graphWith("A", "B", "C", "D");
        tie.addDebt("A", "C", 100);
        tie.addDebt("B", "D", 100);
        assertEquals(List.of("A pays C Rs. 100", "B pays D Rs. 100"),
                asText(new CashFlowMinimizer(tie).minimizeCashFlow()), "tie-breaking order");

        List<Settlement> settlements = minimizer.minimizeCashFlow();
        Map<String, Long> balances = minimizer.calculateNetBalances();
        assertThrows(UnsupportedOperationException.class,
                () -> settlements.add(new Settlement("X", "Y", 1)), "settlement list is read-only");
        assertThrows(UnsupportedOperationException.class,
                () -> balances.put("A", 999L), "balance map is read-only");
    }

    private static void testGreedyLimitation() {
        // Debtors owe 3, 3, 4. Creditors are owed 6, 4.
        // A best plan needs 3 payments. Greedy needs 4, but it is still valid.
        Graph graph = graphWith("D1", "D2", "D3", "C1", "C2");
        graph.addDebt("D1", "C1", 3);
        graph.addDebt("D2", "C1", 3);
        graph.addDebt("D3", "C2", 4);

        List<Settlement> settlements = verifySettlement(graph,
                Map.of("D1", -3L, "D2", -3L, "D3", -4L, "C1", 6L, "C2", 4L));
        assertEquals(4, settlements.size(), "greedy uses 4 payments here");
    }

    // ----------------------------------------------------------------
    // Shared checker
    // ----------------------------------------------------------------

    /**
     * Runs all the standard checks on one graph and returns the settlement.
     * See the explanation in the stage notes for the list of checks.
     */
    private static List<Settlement> verifySettlement(Graph graph, Map<String, Long> expectedBalances) {
        String before = snapshot(graph);
        CashFlowMinimizer minimizer = new CashFlowMinimizer(graph);

        // 1. Net balances are correct and add up to zero.
        Map<String, Long> balances = minimizer.calculateNetBalances();
        assertEquals(expectedBalances, balances, "net balances");

        long sum = 0L;
        long totalOwedByDebtors = 0L;
        int nonZeroCount = 0;
        for (long balance : balances.values()) {
            sum += balance;
            if (balance < 0) {
                totalOwedByDebtors += -balance;
            }
            if (balance != 0) {
                nonZeroCount++;
            }
        }
        assertEquals(0L, sum, "sum of all balances");

        // 2. Every payment is positive and applying them clears every balance.
        List<Settlement> settlements = minimizer.minimizeCashFlow();
        Map<String, Long> working = new LinkedHashMap<>(balances);
        Map<String, Long> paidBy = new HashMap<>();
        Map<String, Long> receivedBy = new HashMap<>();

        for (Settlement s : settlements) {
            assertTrue(s.getAmount() > 0, "payment amount must be positive: " + s);
            assertTrue(working.containsKey(s.getPayer()), "payer must be a participant: " + s);
            assertTrue(working.containsKey(s.getReceiver()), "receiver must be a participant: " + s);
            working.put(s.getPayer(), working.get(s.getPayer()) + s.getAmount());
            working.put(s.getReceiver(), working.get(s.getReceiver()) - s.getAmount());
            paidBy.merge(s.getPayer(), s.getAmount(), Long::sum);
            receivedBy.merge(s.getReceiver(), s.getAmount(), Long::sum);
        }
        for (Map.Entry<String, Long> entry : working.entrySet()) {
            assertEquals(0L, entry.getValue(), "remaining balance of " + entry.getKey());
        }

        // 3. Total paid equals total received (and equals what the debtors owed).
        long totalPaid = 0L;
        for (long value : paidBy.values()) {
            totalPaid += value;
        }
        long totalReceived = 0L;
        for (long value : receivedBy.values()) {
            totalReceived += value;
        }
        assertEquals(totalPaid, totalReceived, "total paid equals total received");
        assertEquals(totalOwedByDebtors, totalPaid, "total paid equals total owed by debtors");

        // 4. The number of payments never exceeds (non-zero people - 1).
        int maxPayments = Math.max(nonZeroCount - 1, 0);
        assertTrue(settlements.size() <= maxPayments,
                "payment count " + settlements.size() + " is above the limit " + maxPayments);

        // 5. The original graph was not changed.
        assertEquals(before, snapshot(graph), "original graph is preserved");

        return settlements;
    }

    // ----------------------------------------------------------------
    // Small helper methods
    // ----------------------------------------------------------------

    /** Creates a graph and adds the given participants in order. */
    private static Graph graphWith(String... names) {
        Graph graph = new Graph();
        for (String name : names) {
            graph.addParticipant(name);
        }
        return graph;
    }

    /** Turns the whole graph into one text, so two graphs can be compared. */
    private static String snapshot(Graph graph) {
        StringBuilder text = new StringBuilder();
        text.append("debts=").append(graph.getDebtCount()).append(';');
        for (String participant : graph.getParticipants()) {
            text.append(participant).append('=').append(graph.getDebts(participant)).append(';');
        }
        return text.toString();
    }

    private static List<String> asText(List<Settlement> settlements) {
        return settlements.stream().map(Settlement::toString).toList();
    }

    private static void runTest(String name, TestCase test) {
        try {
            test.run();
            passed++;
            System.out.println("PASS: " + name);
        } catch (AssertionError e) {
            failed++;
            System.out.println("FAIL: " + name + " -> " + e.getMessage());
        } catch (Exception e) {
            failed++;
            System.out.println("ERROR: " + name + " -> " + e);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertThrows(Class<? extends Throwable> expected, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (expected.isInstance(thrown)) {
                return;
            }
            throw new AssertionError(message + ": expected " + expected.getSimpleName()
                    + " but got " + thrown.getClass().getSimpleName());
        }
        throw new AssertionError(message + ": expected " + expected.getSimpleName()
                + " but nothing was thrown");
    }
}