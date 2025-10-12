# Domain Glossary

This document defines the **ubiquitous language** for the Zero Project Horse Racing System.  
It aligns terminology across business, technical, and regulatory stakeholders.

---

## A

- **Account** – A customer profile used for managing identity and linking to wallets and transactions.
- **All Up** – A configurable chain where winnings from one leg are automatically re-staked on pre-selected bet types in subsequent legs.

---

## B

- **Banker Bet** – A bet where one (or more) horse(s) is fixed in a certain position and combined with other selections.
- **Bet** – A wager placed by a customer on one or more outcomes of a race. Immutable once accepted.
- **Bet Pool** – A collection of all bets of a specific type (Win, Place, Trio, etc.), used to calculate odds and dividends.
- **Box Bet** – A selection method where multiple horses are chosen and all permutations are treated as valid bets.

---

## C

- **Commission** – A percentage of the pool deducted before dividends are distributed. Varies by bet type.
- **Context** – A bounded domain area in the system (e.g., Betting, Account, Event, Integration).
- **Customer** – An individual placing bets via sales terminals or online channels.

---

## D

- **Dead Heat** – A tie in race finishing positions. Pools and dividends are adjusted according to defined rules.
- **Dividend** – The payout amount per unit stake for a winning bet, derived from net pool distribution.
- **Double Bet** – A bet predicting winners of two nominated races.
- **Double Forecast** – A two-leg bet predicting the 1st and 2nd finishers (any order) in each nominated race.
- **Double Trio** – A two-leg bet predicting the top three finishers (any order) in each nominated race.
- **Double Banker** – A selection method fixing two horses in specific placings.

---

## E

- **Event** – A horse race managed in the system (created, opened, closed, settled).
- **Event Info** – Service providing real-time race data, odds, and results to customers.
- **Evens & Odds** – A bet type selecting whether the winning horse’s saddle number is even or odd.

---

## F

- **Forecast Bet** – A bet predicting the 1st and 2nd place finishers; dividend treats the two starters as an unordered pair. (Place Forecast covers any two of the top three placings.)

---

## L

- **Ledger** – Authoritative wallet store that maintains the running balance and enforces currency + idempotency rules.
- **Ledger Entry** – A single transaction persisted by the ledger, capturing `transactionId`, `balanceAfter`, and `occurredAt`.

---

## O

- **Odds** – The calculated payout multiple for a bet, derived from the proportion of pool stake distribution.

---

## P

- **Place Bet** – A bet predicting a horse will finish in 1st, 2nd, or 3rd (depending on field size).
- **Place Forecast** – A bet selecting two horses to fill the top two placings in any order.
- **Pool Updated Event** – Kafka event published when bet pools change due to new bets or recalculated odds.

---

## Q

- **Quadro** – A bet type where the first four finishers are selected in any order.
- **Quartet** – A bet type where the first four finishers are selected in exact order.

---

## R

- **Race** – A scheduled horse racing event provided by a turf club.
- **Race Lifecycle** – The progression of a race through states: Scheduled → Open → Closed → Result Declared → Settled/Cancelled.
- **Refund** – Return of stake in cases of scratched horses or void races.
- **Rule Snapshot** – The rules configuration stored at bet acceptance, ensuring deterministic re-settlement.
- **Roll Bet** – Sequential WIN selections where each leg’s stake is the prior leg’s winnings (or refund).

---

## S

- **Sale Terminal** – A device or application used by customers or operators to place bets and view results.
- **Scratched Horse** – A horse withdrawn from the race after bets have been placed; may result in refunds.
- **Settlement** – The process of finalizing a race’s outcome, distributing dividends, and crediting wallets.
- **Six Up** – A bet type requiring correct selection of winners across six consecutive races.
- **System Bet** – A selection method using grouped picks across multiple legs, producing full cover combinations.

---

## T

- **Terminal → Wagering (REST)** – API boundary between customer-facing terminals and the Wagering Service.
- **Tierce** – A bet type selecting 1st, 2nd, and 3rd finishers in exact order.
- **Transaction** – A wallet entry representing debit, credit, or refund actions.
- **Trio** – A bet type selecting 1st, 2nd, and 3rd finishers in any order.
- **Triple Trio** – A bet type selecting the first three finishers in three nominated races.

---

## W

- **Wallet** – A digital account holding customer funds, used for debits (stakes) and credits (winnings).
- **Wagering Service** – The system’s domain service responsible for validating and recording bets.
- **Win Bet** – A bet predicting a horse to finish 1st.
- **Workflow Orchestrator** – A background service coordinating multi-step processes triggered by system events.

---
