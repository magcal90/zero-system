# Specification Flow (SPEC-FLOW)

## Overview
End-to-end lifecycle of a bet. Selections are stored as **four 64-bit hex bitmasks** (one per placing).  
- WIN/PLACE use only the first mask.  
- Forecast/Exacta use the first two.  
- Tierce/Trio use the first three.  
- Quartet/Quadro use all four.  

---

1. Bettor places bet → Sale Terminal/Online → Wagering Service.  
2. Wagering validates, expands, calculates stake. Selections carried as hex masks.  
3. Wallet debited (online only).  
4. Bet registered in Pool Service.  
5. Ticket issued.  
6. Event Service publishes race results (also as hex masks).  
7. Settlement Service calculates dividends.  
8. Wallet credited (online only).  
9. Notifications sent.  
10. Data sync + monitoring.

---

## Mermaid Diagram

```mermaid
sequenceDiagram
    Bettor->>STS: Place bet
    STS->>WS: Submit bet (with hex masks)
    WS->>ES: Validate race
    WS->>WS: Calculate stake
    WS->>WAL: Debit wallet
    WAL-->>WS: WalletDebited
    WS->>BPS: Register bet
    BPS-->>WS: BetPlaced
    WS->>Bettor: Ticket issued
    ES-->>SS: RaceResultPublished (hex masks)
    SS->>SS: Calculate dividends
    SS-->>WAL: BetSettled
    WAL->>WAL: Credit wallet
    SS-->>NS: Notify
    SS-->>WPS: Publish results
```  
