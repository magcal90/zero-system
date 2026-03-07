# ADR-006: Bitmask-based Bet Selections

## Status
✅ Accepted

## Context
- Bet selections were previously represented as arrays of starter numbers or JSON-encoded masks.  
- This caused inconsistencies between WIN/PLACE (single starter) and exotic bets (multi-starter, banker, system).  
- JSON numeric limits (`2^53`) prevent safe use of raw 64-bit integers across all clients.  
- Efficient settlement requires fast **set membership and combination checks**, which map naturally to bitwise operations.

## Decision
- Represent each bet selection as **an ordered list of unsigned 64-bit bitmasks** (up to nine entries).  
- Encode masks in **hex string format (0x-prefixed)** in APIs and Kafka events.  
- Store masks as `BIGINT UNSIGNED` in the database.  
- Map to `long` (Java) or `uint64` (C++) internally.  
- Pools use masks as follows:  
  - **WIN / PLACE** → first slot only.  
  - **FORECAST / PLACE FORECAST** → first two slots.  
  - **TIERCE / TRIO** → first three slots.  
  - **QUADRO / QUARTET** → first four slots.  
  - **ROLL / Multi-leg products** → subsequent slots represent each leg; banker formats pair slots per leg (banker + rover).

## Consequences
- ✅ **Uniform model**: one representation covers simple, exotic, banker, and multi-leg bets.  
- ✅ **Efficient settlement**: bitwise `&` operations per mask enable O(1) matching.  
- ✅ **Compact storage**: 8 bytes per mask; nine masks cover multi-leg cases while staying cache friendly.  
- ✅ **Portable**: Hex string avoids JSON integer precision issues.  
- ⚠️ **Parsing overhead**: minimal; parse once per request.  
- ⚠️ **Readability**: hex may be less intuitive than starter arrays; mitigated with helper tools.  
- ⚠️ **Starter >64**: would require BigInteger masks or multiple mask words per slot. Currently deemed low risk.

## Alternatives Considered
1. **Starter arrays** → easy to read but expensive to validate/settle.  
2. **Decimal string masks** → safe but slower parsing and longer representation.  
3. **Selection join table** → normalized but heavy on joins and storage.  

## References
- [`betSelection.yaml`](../schemas/bets/betSelection.yaml)  
- [`EVENT-GOVERNANCE.md`](../contracts/events/EVENT-GOVERNANCE.md)
- [`event-catalog.yaml`](../contracts/events/event-catalog.yaml)
- `common-proto/src/main/proto/com/zero/events/race/v1/*.proto`
- [`betTicket.yaml`](../schemas/bets/betTicket.yaml)  
- `SPEC-INDEX.md` (updated with new selection format)  
- `SPEC-FLOW.md` (updated lifecycle description)
