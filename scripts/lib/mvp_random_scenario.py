#!/usr/bin/env python3

from __future__ import annotations

import argparse
import json
import random
import uuid
from dataclasses import dataclass
from typing import Any


@dataclass(frozen=True)
class ProductSpec:
    label: str
    pool_type: str
    pool_code: str
    selection_size: int
    order_matters: bool
    unit_price: int


PRODUCTS: tuple[ProductSpec, ...] = (
    ProductSpec("WIN", "WIN", "WIN", 1, False, 5),
    ProductSpec("PLA", "PLACE", "PLA", 1, False, 5),
    ProductSpec("FCT", "FORECAST", "FCT", 2, True, 2),
    ProductSpec("PFT", "PLACE_FORECAST", "PFT", 2, True, 2),
    ProductSpec("TCE", "TIERCE", "TCE", 3, True, 2),
    ProductSpec("TRO", "TRIO", "TRI", 3, False, 2),
    ProductSpec("QTT", "QUARTET", "QTT", 4, True, 2),
)


def _shuffle_pick(rng: random.Random, runner_count: int, selection_size: int, order_matters: bool) -> list[int]:
    picks = list(range(1, runner_count + 1))
    rng.shuffle(picks)
    selected = picks[:selection_size]
    if not order_matters:
        selected.sort()
    return selected


def _mask_for(runner: int) -> int:
    return 1 << (runner - 1)


def _selection_key(pool_type: str, selected: list[int]) -> str:
    if pool_type in {"FORECAST", "PLACE_FORECAST", "TRIO"}:
        return "-".join(str(v) for v in sorted(selected))
    return "-".join(str(v) for v in selected)


def _selection_payload(pool_type: str, selected: list[int]) -> dict[str, Any]:
    key = _selection_key(pool_type, selected)
    payload: dict[str, Any] = {
        "poolType": pool_type,
        "selectionFormat": "SIMPLE",
        "lineCount": 1,
        "metadata": {
            "selectionKey": key,
            "combination": key,
        },
    }
    if pool_type in {"WIN", "PLACE"}:
        payload["placeMasks"] = [_mask_for(selected[0])]
        payload["metadata"]["runner"] = str(selected[0])
    elif pool_type in {"FORECAST", "TIERCE", "QUARTET"}:
        payload["placeMasks"] = [_mask_for(v) for v in selected]
    else:
        union = 0
        for value in selected:
            union |= _mask_for(value)
        payload["placeMasks"] = [union]
    return payload


def _stable_uuid(seed: int, *parts: str) -> str:
    name = ":".join((str(seed), *parts))
    return str(uuid.uuid5(uuid.NAMESPACE_URL, name))


def _stake_for(rng: random.Random, unit_price: int) -> float:
    multiplier = rng.randint(1, 10)
    return float(unit_price * multiplier)


def _winning_selection_for(spec: ProductSpec, official: list[int]) -> list[int]:
    if spec.pool_type == "WIN":
        return [official[0]]
    if spec.pool_type == "PLACE":
        return [official[0]]
    if spec.pool_type == "FORECAST":
        return [official[0], official[1]]
    if spec.pool_type == "PLACE_FORECAST":
        return sorted([official[0], official[1]])
    if spec.pool_type == "TIERCE":
        return [official[0], official[1], official[2]]
    if spec.pool_type == "TRIO":
        return sorted([official[0], official[1], official[2]])
    if spec.pool_type == "QUARTET":
        return [official[0], official[1], official[2], official[3]]
    raise ValueError(f"unsupported pool_type: {spec.pool_type}")


def generate(seed: int, bets_per_pool: int, runner_count: int) -> dict[str, Any]:
    if bets_per_pool < 1:
        raise ValueError("bets_per_pool must be >= 1")
    if runner_count < 6:
        raise ValueError("runner_count must be >= 6")

    rng = random.Random(seed)
    official = _shuffle_pick(rng, runner_count, 4, True)
    pools: list[dict[str, str]] = []
    bets: list[dict[str, Any]] = []
    accounts: set[str] = set()

    for spec in PRODUCTS:
        pool_id = _stable_uuid(seed, "pool", spec.label)
        pools.append(
            {
                "label": spec.label,
                "poolType": spec.pool_type,
                "poolCode": spec.pool_code,
                "poolId": pool_id,
            }
        )
        for idx in range(1, bets_per_pool + 1):
            account_slot = ((idx - 1) % 4) + 1
            account_id = _stable_uuid(seed, "account", spec.label, str(account_slot))
            stake = _stake_for(rng, spec.unit_price)
            if idx == 1:
                selected = _winning_selection_for(spec, official)
            else:
                selected = _shuffle_pick(rng, runner_count, spec.selection_size, spec.order_matters)
            selection = _selection_payload(spec.pool_type, selected)
            bet_id = _stable_uuid(seed, "bet", spec.label, str(idx))
            ticket_id = _stable_uuid(seed, "ticket", spec.label, str(idx))
            request_id = _stable_uuid(seed, "request", spec.label, str(idx))
            accounts.add(account_id)
            bets.append(
                {
                    "label": spec.label,
                    "poolId": pool_id,
                    "accountId": account_id,
                    "betId": bet_id,
                    "ticketId": ticket_id,
                    "requestId": request_id,
                    "stake": stake,
                    "selection": selection,
                }
            )

    scenario = {
        "seed": seed,
        "runnerCount": runner_count,
        "betsPerPool": bets_per_pool,
        "race": {
            "raceId": _stable_uuid(seed, "race"),
            "meetingId": _stable_uuid(seed, "meeting"),
            "raceNumber": 1,
            "meetingName": "MVP Randomized Meeting",
            "venue": "MVP Randomized Venue",
        },
        "pools": pools,
        "accounts": sorted(accounts),
        "bets": bets,
        "officialOutcome": "-".join(str(v) for v in official),
    }
    return scenario


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate deterministic randomized MVP scenario JSON.")
    parser.add_argument("--seed", type=int, required=True)
    parser.add_argument("--bets-per-pool", type=int, default=4)
    parser.add_argument("--runner-count", type=int, default=12)
    parser.add_argument("--output", type=str, default="-")
    args = parser.parse_args()

    scenario = generate(args.seed, args.bets_per_pool, args.runner_count)
    rendered = json.dumps(scenario, separators=(",", ":"))
    if args.output == "-":
        print(rendered)
    else:
        with open(args.output, "w", encoding="utf-8") as handle:
            handle.write(rendered)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
