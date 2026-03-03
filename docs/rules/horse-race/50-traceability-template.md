# Rulebook Traceability Template

Use this file to keep PDF rules, YAML specs, and code aligned.

| Rulebook Ref | Rule Summary | Policy / Component | Spec / Schema | Tests | Notes |
|---|---|---|---|---|---|
| Appendix A1 Win Betting / Dead Heat | net pool split across backed dead-heat horses | `WinDeadHeatPolicy` (settlement-service) | `docs/schemas/settlement/dead-heat.yaml` | `WinDeadHeatPolicyTest` |  |
| Rulebook §4.8 Rounding | rounding policy configurable | `DividendRoundingPolicy` | `rounding-policy.yaml` | `RoundingPolicyPropertyTest` | align with ADR-XXX |
