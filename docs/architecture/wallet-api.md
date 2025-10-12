# Wallet API (Online Accounts)

Auth: OIDC/JWT; mTLS for service-to-service.

## POST /wallets/{walletId}/debits
Idempotent by `referenceId` (betId).
Body: { "amount": number, "referenceId": string }
Responses: 202 (Accepted), 409 (Duplicate), 422 (Insufficient/Frozen)

## POST /wallets/{walletId}/refunds
Idempotent by `referenceId`.
Body: { "amount": number, "referenceId": string }

## POST /wallets/{walletId}/payouts
Idempotent by `referenceId`.
Body: { "amount": number, "referenceId": string }

## GET /wallets/{walletId}
Returns balance + recent transactions.
