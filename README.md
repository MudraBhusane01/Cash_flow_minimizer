# Cash Flow Minimizer Using Graph (Java Implementation)

A Java console application that reduces the number of payments needed to settle debts among a group of people. It is a Data Structures and Algorithms (DSA) microproject. The debts are stored in a manually implemented directed, weighted graph, and a greedy algorithm proposes the settlement.

## Table of Contents

1. [Project Overview](#project-overview)
2. [Problem Statement](#problem-statement)
3. [Objectives](#objectives)
4. [Functional Requirements](#functional-requirements)
5. [Technology Used](#technology-used)
6. [Project Structure](#project-structure)
7. [Graph Representation](#graph-representation)
8. [Algorithm Explanation](#algorithm-explanation)
9. [Pseudocode](#pseudocode)
10. [Time and Space Complexity](#time-and-space-complexity)
11. [Installation Requirements](#installation-requirements)
12. [Compilation and Execution](#compilation-and-execution)
13. [Example Input and Output](#example-input-and-output)
14. [Testing Instructions](#testing-instructions)
15. [Design Rules and Assumptions](#design-rules-and-assumptions)
16. [Limitations](#limitations)
17. [Project Status](#project-status)
18. [References](#references)
19. [AI Assistance Disclosure](#ai-assistance-disclosure)

## Project Overview

In a group, many debts can exist at the same time. For example:

- A owes B Rs. 500
- B owes C Rs. 300
- C owes A Rs. 200

Paying every debt separately takes three payments. Looking at what each person owes or is owed **in total** (their *net balance*) shows that fewer payments are enough.

This project:

1. Stores participants and debts in a directed, weighted graph (adjacency list).
2. Calculates the net balance of every participant.
3. Uses a greedy algorithm to propose a short list of payments after which everyone's balance is zero.
4. Offers an interactive console menu to try it.

## Problem Statement

Given a group of participants and the debts between them, find a set of payments that settles all debts so that every participant's final balance is zero, using as few payments as reasonably possible.

## Objectives

- Represent participants and debts with a manually implemented adjacency-list graph (no graph library).
- Calculate the net balance of every participant.
- Generate a valid settlement using a greedy algorithm.
- Make sure every balance is zero after the proposed payments are applied.
- Provide an interactive console menu for demonstration.
- Validate input and handle edge cases without crashing.
- Verify correctness with automated tests.
- Use meaningful, incremental Git commits.

## Functional Requirements

| ID | Requirement |
|----|-------------|
| FR1 | Add a participant (null, blank and duplicate names are handled). |
| FR2 | Add a debt from a debtor to a creditor, between existing participants only. |
| FR3 | Reject self-debts, and zero or negative amounts. |
| FR4 | Combine repeated debts between the same debtor and creditor by adding the amounts. |
| FR5 | Display the graph and its debts. |
| FR6 | Calculate and display each participant's net balance. |
| FR7 | Propose a settlement using the greedy algorithm, without changing the original graph. |
| FR8 | Load sample data safely, without doubling amounts if loaded twice. |
| FR9 | Show clear error messages for invalid menu choices, names and amounts. |

## Technology Used

| Item | Choice |
|------|--------|
| Language | Java |
| Target JDK | Java 21 or later (developed with JDK 23) |
| IDE | Visual Studio Code |
| Application type | Console-based |
| Graph representation | Manual adjacency list |
| Algorithm | Greedy cash-flow settlement |
| Testing | Plain Java test program (no JUnit, Maven or Gradle) |
| Version control | Git and GitHub |
| External libraries | None |

Java collections (`LinkedHashMap`, `ArrayList`, `List`) are used only as supporting structures. The graph itself (vertices, directed weighted edges and adjacency lists) is implemented in `Graph.java`.

## Project Structure

```text
Cash_Flow_Minimizer_Java/
|-- src/
|   |-- Main.java                  Console menu (input and output only)
|   |-- Graph.java                 Directed weighted graph (adjacency list)
|   |-- CashFlowMinimizer.java     Net balances and greedy settlement
|   |-- Settlement.java            One proposed payment (immutable)
|-- test/
|   |-- CashFlowMinimizerTest.java Automated tests
|-- report/
|   |-- microproject_report.md     (to be added)
|-- presentation/
|   |-- slides_outline.md          (to be added)
|-- README.md
|-- .gitignore
```

All Java files use the default package, so they compile with plain `javac`.

| Class | Responsibility |
|-------|----------------|
| `Graph` | Stores participants and debts, validates input, and returns read-only copies of its data. |
| `CashFlowMinimizer` | Reads a `Graph`, calculates net balances, and proposes a settlement. It never modifies the graph. |
| `Settlement` | One payment: payer, receiver and a positive amount. Immutable. |
| `Main` | Menu, input reading and messages. It contains no algorithm logic. |

## Graph Representation

- Each **participant** is a **vertex**.
- Each **debt** is a **directed, weighted edge** from the debtor to the creditor. The weight is the amount owed.

The graph is stored as an **adjacency list**: for every participant there is a list of the debts that start at that participant.

Example (A owes B 500, B owes C 300, C owes A 200):

```text
A -> [ B (500) ]
B -> [ C (300) ]
C -> [ A (200) ]
```

```text
    500        300
 A ------> B ------> C
 ^                   |
 |       200         |
 +-------------------+
```

In code, the adjacency list is a `LinkedHashMap<String, List<DebtEdge>>`. `DebtEdge` is a small private class that stores the creditor and the amount. Insertion order is preserved so that output is always in the same order.

The adjacency list is a good fit because the graph is sparse (usually far fewer debts than all possible pairs) and the algorithm needs the outgoing debts of each person. An adjacency matrix would use O(V^2) space even when there are few debts.

## Algorithm Explanation

### Step 1: Net balances

```text
Net Balance = Total Receivables - Total Payables
```

- Negative balance: the participant is a **debtor** and must pay.
- Positive balance: the participant is a **creditor** and will receive.
- Zero balance: the participant is already settled.

All net balances always add up to 0, because every rupee one person owes is a rupee another person is owed.

| Person | Receivables | Payables | Net balance |
|--------|-------------|----------|-------------|
| A | 200 | 500 | -300 |
| B | 500 | 300 | +200 |
| C | 300 | 200 | +100 |

### Step 2: Greedy settlement

Work on a **copy** of the balances (the graph is never changed). Repeatedly:

1. Pick the **largest debtor** (most negative balance).
2. Pick the **largest creditor** (most positive balance).
3. The payment is the **smaller** of what the debtor owes and what the creditor is owed.
4. Record the payment and update both working balances.

Stop when nobody owes anything.

| Round | Largest debtor | Largest creditor | Payment | Balances after |
|-------|----------------|------------------|---------|----------------|
| 1 | A (300) | B (200) | A pays B 200 | A = -100, B = 0, C = +100 |
| 2 | A (100) | C (100) | A pays C 100 | all zero |

**Tie-breaking rule:** if several participants have the same balance, the one **added to the graph first** is chosen. This makes the output the same every time.

### Why it works

Each round makes at least one participant's balance exactly zero, and a person at zero is never chosen again. Since balances always sum to zero, a debtor always has a creditor to pay. If `k` participants have a non-zero balance, at most `k - 1` payments are needed.

### Why it is valid but not always minimum

The greedy algorithm always produces a **valid** settlement. It does **not** always produce the **fewest** payments.

Example: three debtors owe 3, 3 and 4, and two creditors are owed 6 and 4.

- A best plan uses **3** payments: 3 and 3 go to the creditor owed 6, and 4 goes to the creditor owed 4.
- The greedy algorithm uses **4** payments.

Finding the true minimum means splitting the participants into the largest possible number of groups whose balances each sum to zero. This is a hard problem (NP-hard). The greedy method is a standard, practical approximation. This case is included in the automated tests.

## Pseudocode

```text
FUNCTION calculateNetBalances(graph):
    FOR each participant p in graph:
        receivables[p] <- 0
        payables[p] <- 0
    FOR each participant debtor in graph:
        FOR each debt (debtor -> creditor, amount):
            payables[debtor] <- payables[debtor] + amount
            receivables[creditor] <- receivables[creditor] + amount
    FOR each participant p:
        balance[p] <- receivables[p] - payables[p]
    RETURN balance

FUNCTION minimizeCashFlow(graph):
    working <- copy of calculateNetBalances(graph)
    settlements <- empty list
    LOOP:
        debtor <- participant with the most negative working balance
                  (ties: added to graph first)
        IF no debtor exists: STOP
        creditor <- participant with the most positive working balance
                    (ties: added to graph first)
        amount <- MIN(-working[debtor], working[creditor])
        add Settlement(debtor pays creditor, amount) to settlements
        working[debtor] <- working[debtor] + amount
        working[creditor] <- working[creditor] - amount
    CHECK that every working balance is 0
    RETURN settlements
```

## Time and Space Complexity

Let V be the number of participants, E the number of distinct debts, and d the number of debts owed by one participant.

| Operation | Time | Notes |
|-----------|------|-------|
| `addParticipant` | O(1) average | Hash map insertion |
| `addDebt` | O(d) | Searches one adjacency list for an existing edge |
| `hasParticipant` | O(1) average | |
| `getParticipants` | O(V) | Returns a read-only copy |
| `getDebts` | O(d) | Returns a read-only copy |
| `getDebtAmount` | O(d) | |
| `displayGraph` | O(V + E) | |
| `calculateNetBalances` | O(V + E) | |
| `minimizeCashFlow` | O(V^2) | At most V - 1 rounds, each scanning V people |
| Whole pipeline (balances + settlement) | O(V^2 + E) | |

**Space:** the graph uses O(V + E). The settlement algorithm uses O(V) extra space for the working balances and the payment list.

## Installation Requirements

- **JDK 21 or later.** Check with:

```powershell
java -version
javac -version
```

- Git (only to clone the repository).
- No other software, libraries or build tools are needed.

Clone the project:

```powershell
git clone https://github.com/YOUR-USERNAME/YOUR-REPOSITORY-NAME.git
cd YOUR-REPOSITORY-NAME
```

## Compilation and Execution

Run all commands from the **project root** (the folder that contains `src`).

Compile the application:

```powershell
javac -d out src\*.java
```

Run the application:

```powershell
java -cp out Main
```

The `out` folder holds compiled files. It is created by the compiler and ignored by Git.

## Example Input and Output

Start the program, choose option 6 (Load Sample Data), then options 3, 4 and 5.

```text
Welcome to the Cash Flow Minimizer (Graph + Greedy Algorithm)

==============================
   CASH FLOW MINIMIZER
==============================
1. Add Participant
2. Add Debt
3. Display Graph
4. Display Net Balances
5. Minimize Cash Flow
6. Load Sample Data
7. Exit
------------------------------
Enter your choice (1-7): 6
Sample data loaded: A owes B Rs. 500, B owes C Rs. 300, C owes A Rs. 200.

Enter your choice (1-7): 3
Debt Graph (3 participants, 3 debts)
----------------------------------------
  A owes: B (Rs. 500)
  B owes: C (Rs. 300)
  C owes: A (Rs. 200)

Enter your choice (1-7): 4
Net Balances
----------------------------------------
  A: Rs. -300  (owes money)
  B: Rs. 200  (is owed money)
  C: Rs. 100  (is owed money)
----------------------------------------
Sum of all balances: Rs. 0

Enter your choice (1-7): 5
Settlement Plan (greedy)
----------------------------------------
  1. A pays B Rs. 200
  2. A pays C Rs. 100
----------------------------------------
Payments needed: 2 (original debts: 3)
```

(The menu is printed again after every action; it is shortened here.)

Example of an error message (Add Debt with an unknown participant):

```text
Error: Unknown participant: 'Z'. Add the participant first.
```

## Testing Instructions

The automated tests are a plain Java program. They need no extra libraries.

Compile the source files and the tests:

```powershell
javac -d out src\*.java test\CashFlowMinimizerTest.java
```

Run the tests:

```powershell
java -cp out CashFlowMinimizerTest
```

A successful run ends with:

```text
=== Result ===
Passed: 12   Failed: 0
```

The program exits with code 0 if all tests pass and 1 if any test fails (`echo $LASTEXITCODE` in PowerShell shows the code).

**What is tested:** empty graph, single participant, one debt, circular debts, overlapping debts, a participant with zero net balance, duplicate debts, invalid amounts, unknown or invalid participants, disconnected groups, deterministic and read-only results, and the case where greedy is valid but not minimum.

**What is verified for settlements:**

- Net balances are correct and sum to zero.
- Every payment amount is positive.
- Applying all payments leaves every balance at zero.
- Total paid equals total received.
- The number of payments never exceeds (people with a non-zero balance - 1).
- The original graph is unchanged.
- Invalid inputs are rejected as documented.

## Design Rules and Assumptions

- Participant names are **trimmed** and **case-sensitive** (`A` and `a` are different people).
- Adding a participant that already exists changes nothing (`addParticipant` returns `false`).
- Repeated debts from the same debtor to the same creditor are **combined by adding amounts**.
- A debt in the **opposite direction** is kept as a separate edge. It is cancelled later through net balances.
- Amounts are **whole rupees** stored as `long`. Decimal amounts are rejected.
- The menu accepts a single debt of at most Rs. 1,000,000,000,000. `Graph` itself accepts any positive `long`.
- If combining amounts would overflow `long`, the debt is rejected and the graph is left unchanged.
- Output uses `Rs.` instead of the rupee symbol, because the Windows console may display the symbol incorrectly.
- Loading sample data builds a new graph and replaces the old one (after confirmation), so repeated loading never doubles amounts.

## Limitations

- The greedy algorithm gives a valid settlement but **not always the minimum number of payments**. The true minimum is an NP-hard problem.
- The proposed payments may be between people who had no original debt. The plan settles balances; it does not follow the original debt edges.
- Whole rupees only, with no decimal or paise support.
- No option to edit or remove a debt or participant.
- Data is kept in memory only. Nothing is saved when the program exits.
- Console interface only, with no graphical interface.
- Names are case-sensitive, so `Ravi` and `ravi` are different participants.

## Project Status

| Stage | Description | Status |
|-------|-------------|--------|
| 1 | Initial project setup | Done |
| 2 | Graph implementation | Done |
| 3 | Net balance calculation | Done |
| 4 | Greedy settlement algorithm | Done |
| 5 | Interactive console application | Done |
| 6 | Input validation and edge cases | Done |
| 7 | Automated tests | Done |
| 8 | Final README | Done |
| 9 | Microproject report | Pending |
| 10 | Presentation outline | Pending |

## References

- Oracle. *Java SE Documentation* (`java.util` collections, `Scanner`, `Math.addExact`). https://docs.oracle.com/en/java/javase/
- Git documentation. https://git-scm.com/doc
- Course textbook and lecture notes on graphs and greedy algorithms: [ADD YOUR COURSE REFERENCES HERE]

## AI Assistance Disclosure

An AI assistant (Claude, by Anthropic) was used as a guide for this project. It helped plan the stages, explain graph and greedy-algorithm concepts, draft the Java code, tests and documentation, and suggest the Git commit structure. The AI could not run the code, so all code was copied, compiled, run and tested by the project author(s) on their own computer. The author(s) reviewed the work and are responsible for the final project.