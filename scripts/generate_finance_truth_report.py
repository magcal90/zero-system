#!/usr/bin/env python3
from __future__ import annotations

import argparse
import json
import os
from datetime import datetime, timezone
from decimal import Decimal
from pathlib import Path


def as_decimal(value: object) -> Decimal:
    if value is None:
        return Decimal("0")
    if isinstance(value, (int, float, str)):
        return Decimal(str(value))
    return Decimal("0")


def sum_wallet_amounts(wallet_payload: object) -> tuple[Decimal, Decimal]:
    debit = Decimal("0")
    credit = Decimal("0")
    if not isinstance(wallet_payload, dict):
        return debit, credit
    txns = wallet_payload.get("transactions")
    if not isinstance(txns, list):
        return debit, credit
    for txn in txns:
        if not isinstance(txn, dict):
            continue
        typ = str(txn.get("type") or txn.get("transactionType") or "").upper()
        amount = as_decimal(txn.get("amount") or txn.get("value") or txn.get("delta"))
        if amount < 0:
            amount = -amount
        if "DEBIT" in typ:
            debit += amount
        elif "CREDIT" in typ or "PAYOUT" in typ or "REFUND" in typ:
            credit += amount
    return debit, credit


def sum_settlement_amounts(settlement_payload: object) -> tuple[Decimal, Decimal, Decimal]:
    total_stake = Decimal("0")
    total_payout = Decimal("0")
    total_refund = Decimal("0")

    if not isinstance(settlement_payload, dict):
        return total_stake, total_payout, total_refund

    bets = settlement_payload.get("bets")
    if isinstance(bets, list):
        for bet in bets:
            if not isinstance(bet, dict):
                continue
            total_stake += as_decimal(bet.get("stake"))
            total_payout += as_decimal(bet.get("payout"))
            total_refund += as_decimal(bet.get("refund"))

    if total_payout == 0:
        total_payout = as_decimal(settlement_payload.get("totalPayout"))
    if total_stake == 0:
        total_stake = as_decimal(settlement_payload.get("totalStake"))

    return total_stake, total_payout, total_refund


def quantize2(value: Decimal) -> Decimal:
    return value.quantize(Decimal("0.01"))


def load_json(path: Path) -> object:
    if not path.exists():
        return {}
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception:
        return {}


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate finance truth report from runtime artifacts.")
    parser.add_argument("--wallet", default="/tmp/int001-wallet.json", help="Wallet artifact path")
    parser.add_argument("--settlement", default="/tmp/int001-settlement.json", help="Settlement artifact path")
    parser.add_argument("--summary", default="/tmp/mvp2-readiness-summary.json", help="Readiness summary path")
    parser.add_argument("--out", default="/tmp/finance-truth-report.json", help="Output report path")
    parser.add_argument("--run-id", default="", help="Optional run id override")
    args = parser.parse_args()

    wallet_path = Path(args.wallet)
    settlement_path = Path(args.settlement)
    summary_path = Path(args.summary)
    out_path = Path(args.out)

    wallet_doc = load_json(wallet_path)
    settlement_doc = load_json(settlement_path)
    summary_doc = load_json(summary_path)

    wallet_debit, wallet_credit = sum_wallet_amounts(wallet_doc)
    total_stake, total_payout, total_refund = sum_settlement_amounts(settlement_doc)
    derived_stake = False
    if total_stake == 0 and wallet_debit > 0:
        total_stake = wallet_debit
        derived_stake = True

    delta_debit = quantize2(wallet_debit - total_stake)
    delta_credit = quantize2(wallet_credit - (total_payout + total_refund))
    status = "PASS" if delta_debit == 0 and delta_credit == 0 else "FAIL"

    run_id = args.run_id or str(summary_doc.get("runId") or os.environ.get("GATE_RUN_ID") or "unknown")
    currency = str(settlement_doc.get("currency") or wallet_doc.get("currency") or "HKD")

    doc = {
        "version": 1,
        "generatedAt": datetime.now(timezone.utc).isoformat().replace("+00:00", "Z"),
        "runId": run_id,
        "currency": currency,
        "totals": {
            "totalStake": float(quantize2(total_stake)),
            "totalPayout": float(quantize2(total_payout)),
            "totalRefund": float(quantize2(total_refund)),
            "walletDebits": float(quantize2(wallet_debit)),
            "walletCredits": float(quantize2(wallet_credit))
        },
        "reconciliation": {
            "status": status,
            "deltaDebitVsStake": float(delta_debit),
            "deltaCreditVsPayoutPlusRefund": float(delta_credit)
        },
        "sources": {
            "walletArtifact": str(wallet_path),
            "settlementArtifact": str(settlement_path),
            "readinessSummary": str(summary_path)
        },
        "derivations": {
            "totalStakeDerivedFromWalletDebits": derived_stake
        }
    }

    out_path.write_text(json.dumps(doc, indent=2), encoding="utf-8")
    print(f"[FINANCE-TRUTH] report={out_path} status={status}")
    return 0 if status == "PASS" else 2


if __name__ == "__main__":
    raise SystemExit(main())
