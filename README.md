# Cash Flow Minimizer Using Graph (Java Implementation)

A Java console application that reduces the number of cash transactions needed to settle debts among multiple participants. The project is a Data Structures and Algorithms (DSA) microproject.

## Project Overview

In a group of people, many debts can exist at the same time. For example:

- A owes B ₹500
- B owes C ₹300
- C owes A ₹200

Instead of making three payments, the group can settle everything with fewer payments by looking at what each person owes or is owed **in total** (their *net balance*).

This project models the debts as a **directed, weighted graph**, calculates each participant's net balance, and uses a **greedy algorithm** to propose a simple set of payments.

## Objectives

- Represent participants and debts using a manually implemented adjacency-list graph.
- Calculate the net balance of every participant.
- Generate a valid settlement using a greedy algorithm.
- Make sure every participant's final balance is zero after settlement.
- Build an interactive console menu for demonstration.
- Add automated tests for correctness and edge cases.
- Practice good Git and GitHub habits with meaningful, incremental commits.

## Key Formula

```text
Net Balance = Total Receivables - Total Payables
```

- Negative balance: the participant owes money (debtor).
- Positive balance: the participant is owed money (creditor).

## Technology Stack

| Item | Choice |
|------|--------|
| Language | Java |
| Target JDK | Java 21 or later |
| IDE | Visual Studio Code |
| Application type | Console-based |
| Graph representation | Manual adjacency list (no external graph library) |
| Algorithm | Greedy cash-flow settlement |
| Version control | Git and GitHub |
| External libraries | None initially |

## Planned Project Structure

```text
Cash_Flow_Minimizer_Java/
|-- src/
|   |-- Main.java
|   |-- Graph.java
|   |-- CashFlowMinimizer.java
|   |-- Settlement.java
|-- test/
|   |-- CashFlowMinimizerTest.java
|-- report/
|   |-- microproject_report.md
|-- presentation/
|   |-- slides_outline.md
|-- README.md
|-- .gitignore
```

## Project Status

**Stage 1 - Initial setup: complete.**

The project is at the starting point. Only the README and `.gitignore` exist. Source code will be added step by step.

| Stage | Description | Status |
|-------|-------------|--------|
| 1 | Initial project setup | Done |
| 2 | Graph implementation | Pending |
| 3 | Net balance calculation | Pending |
| 4 | Greedy settlement algorithm | Pending |
| 5 | Interactive console application | Pending |
| 6 | Input validation and edge cases | Pending |
| 7 | Automated tests | Pending |
| 8 | Final README | Pending |
| 9 | Microproject report | Pending |
| 10 | Presentation outline | Pending |

## Note on the Algorithm

The greedy algorithm always produces a **valid** settlement, but it does not always guarantee the **globally minimum** number of transactions for every possible input. This will be explained in detail in the final documentation.

## AI Assistance Disclosure

An AI assistant is being used as a guide for planning, explaining concepts, and drafting code and documentation. All code is reviewed, run, and tested by the project author(s).