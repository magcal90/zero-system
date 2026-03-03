# DATA MODELS

This document indexes the canonical YAML schemas used in the Zero Project.  
Schemas are stored under `docs/schemas/` and represent the source of truth for entities, events, and settlements.

---

## 1. Accounts & Wallets

- **[account.yaml](../schemas/accounts/account.yaml)**  
  Defines an online betting account.
    - `accountId`, `username`, `walletId`, `status`.

- **[wallet.yaml](../schemas/accounts/wallet.yaml)**  
  Defines a bettor’s wallet, balance, and linked transactions.
    - `walletId`, `balance`, `currency`, `status`.

- **[transaction.yaml](../schemas/accounts/transaction.yaml)**  
  Immutable transaction ledger entry.
    - `transactionId`, `walletId`, `type`, `amount`, `balanceAfter`.

---

## 2. Betting

- **[channelCodes.yaml](../schemas/bets/channelCodes.yaml)**  
  Shared enumeration of sales channels (retail terminals, kiosk, online app, etc.).

- **[betTicket.yaml](../schemas/bets/betTicket.yaml)**  
  Ticket issued in response to a bet slip submission. Captures ticket metadata, accepted/rejected bet counts, and embeds the original slip payload as well as the adjudicated bets.
    - `ticketId`, `channel`, `submittedAt`, `status`, `bets[]`, `slip`.

- **[bet.yaml](../schemas/bets/bet.yaml)**  
  Canonical bet entry produced from a ticket. Stores monetary breakdown, lifecycle timestamps, and the parent `ticketId` for each bet.
    - `betId`, `ticketId`, `betType`, `selections[]`, `betUnit`, `baseStake`, `combinationsCount`, `totalStake`, `currency`, lifecycle timestamps/metadata.

- **[betSelection.yaml](../schemas/bets/betSelection.yaml)**  
  Encodes an individual selection using up to nine unsigned 64-bit masks plus the capture format.
    - `poolType`, `selectionFormat`, `placeMasks[]`, optional `lineCount`, `metadata`.

- **[bet-types.yaml](../schemas/bets/bet-types.yaml)**  
  Catalogue of supported bet products and storage semantics used by bitmap codecs.

- **[multiLegBet.yaml](../schemas/bets/multiLegBet.yaml)**  
  Aggregate view for multi-leg roll bets (legacy reference; superseded by the ticket/bet/selection model above).

---

## 3. Racing

- **[clubMeeting.yaml](../schemas/racing/clubMeeting.yaml)**  
  Defines a race meeting (fixture).
    - `meetingId`, `fixtureDate`, `venue`, `races`.

- **race.yaml** (future extension)  
  Could be split from meeting if races need standalone schema.
    - `raceId`, `localStartTime`, `operatorStartTime`, `pools`.

---

## 4. Settlement

- **[dividend.yaml](../schemas/settlement/dividend.yaml)**  
  Dividend declaration for a pool.
    - `dividendId`, `poolId`, `raceId`, `winningSelections`, `dividendPerUnit`, `carryForward`.

---

## 5. Events (JSON Schemas)

Defined in **[EVENT-SCHEMA.md](EVENT-SCHEMA.md)** with canonical protobuf contracts under `common-proto/src/main/proto/com/zero/events/`.  
Examples:

- `RaceOpened`, `RaceClosed`, `HorseScratched` (Event Service).
- `PoolUpdated` (Bet Pool Service).
- `DividendDeclared`, `RaceResultPublished` (Settlement Service).
- `BetPlaced`, `BetSettled` (Wagering Service).

---

## Notes

- **Canonical Source**: YAML schemas in `/docs/schemas/`.
- **Code Generation**: These can be used to generate Java classes, database migrations, or API contracts.
- **Docs Cross-Reference**:
    - `BET-RULES.md` defines pool types & selection methods.
    - `ROUNDING-RULES.md` defines payout rounding rules.
    - `EVENT-SCHEMA.md` defines lifecycle & settlement event formats.
    - `USECASES/UC-001-PlaceBet.md` details the ticket → bet adjudication workflow.
