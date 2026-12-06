# Order Payment Verification Architecture (`ONLINE QUIZ`)

This document defines the production Firebase + Android + Web Admin payment verification architecture for **bKash**, **Nagad**, **Rocket**, and **Upay** deposits, auto-verification, manual admin review, idempotency, receipts, and security rules.

---

## 1. End-to-End Verification Flow

```
  [Student Add Money UI]
          │
          ├── 1. Reads live `app_config/wallet_settings`
          │      - Checks `walletEnabled`, `depositMode` ("auto" | "manual"),
          │        `autoVerifyEnabled`, `methodEnabled`, `providerNumbers`, limits
          │
          ├── 2. Calls Cloud Function `submitDepositRequest` (asia-southeast1)
          │
          ├── 3. Server Validation & Mode Branching
          │      ├─ Rejects if method disabled, amount out of bounds, or TrxID already used
          │      ├─ Generates deterministic `receiptId` (`RCP-...`) and `modeAtSubmission`
          │      │
          │      ├─ IF `depositMode == "auto"` (`autoVerifyEnabled == true`):
          │      │    ├─ Checks Firestore `auto_payment_records/{provider}_{trxId}` or `{trxId}`
          │      │    ├─ Checks RTDB `/auto_payments/...`, `/Auto Pay/...`, `/sms_inbox/...`
          │      │    ├─ Requires: exact `provider` match, `|amount - recAmount| < 0.01`, `status == "unused"`
          │      │    ├─ MATCHED  -> Atomic transaction:
          │      │    │     1) Marks `auto_payment_records` + RTDB source `claimed`
          │      │    │     2) Credits `wallet_accounts/{uid}` (`addMoneyBalance` + `totalBalance`)
          │      │    │     3) Writes `deposit_requests` (`status: "approved"`, `autoVerified: true`, `verifiedBy: "firebase_auto"`)
          │      │    │     4) Writes `wallet_transactions` (`dep_{reqId}`) with full receipt metadata
          │      │    │     5) Syncs RTDB `wallet_mirrors/{uid}` & pushes user notification
          │      │    └─ NO MATCH -> Keeps `status: "pending"`, `autoVerified: false` (never fake-approves)
          │      │
          │      └─ IF `depositMode == "manual"` (`autoVerifyEnabled == false`):
          │           └─ Writes `deposit_requests` (`status: "pending"`, `autoVerified: false`, `modeAtSubmission: "manual"`)
          │
          └── 4. Admin Console / App Review (`reviewDepositRequest`)
                 ├─ Approve -> Atomic transaction updates `deposit_requests`, credits `wallet_accounts/{uid}`,
                 │             writes `wallet_transactions` receipt (`verifiedBy: adminUid`), notifies user
                 └─ Reject  -> Marks `status: "rejected"`, stores `adminNote`, zero balance change, notifies user
```

---

## 2. Supported Payment Methods

- **bKash** (`bkash`)
- **Nagad** (`nagad`)
- **Rocket** (`rocket`)
- **Upay** (`upay`)

Each provider supports:
- Independent merchant / agent / personal payout number (`providerNumbers[provider]`)
- Independent enable/disable switch (`methodEnabled[provider]`)
- Quick copy & USSD/App payment guidance inside `AddMoneyFlowView`

---

## 3. Data Schema (Firestore + Realtime Database)

### 3.1 `app_config/wallet_settings` (Firestore)
```json
{
  "walletEnabled": true,
  "autoVerifyEnabled": true,
  "depositMode": "auto",
  "minDeposit": 20,
  "maxDeposit": 25000,
  "defaultDepositAmount": 100,
  "minWithdraw": 50,
  "maxWithdraw": 25000,
  "quickDepositAmounts": [50, 100, 200, 500],
  "providerNumbers": {
    "bkash": "01XXXXXXXXX",
    "nagad": "01XXXXXXXXX",
    "rocket": "01XXXXXXXXX",
    "upay": "01XXXXXXXXX"
  },
  "methodEnabled": {
    "bkash": true,
    "nagad": true,
    "rocket": true,
    "upay": true
  }
}
```

### 3.2 `deposit_requests/{requestId}` (Firestore)
```json
{
  "receiptId": "RCP-REQID123",
  "userId": "uid",
  "userEmail": "student@example.com",
  "provider": "bkash",
  "amount": 100,
  "trxId": "CGA9X812KL",
  "senderNumber": "017XXXXXXXX",
  "merchantNumber": "018XXXXXXXX",
  "modeAtSubmission": "auto",
  "verificationSource": "auto_record | rtdb_auto_pay | sms_inbox | manual_review",
  "status": "pending | approved | rejected",
  "autoVerified": false,
  "verifiedBy": "firebase_auto | admin_uid | ''",
  "adminNote": "",
  "createdAt": "ServerTimestamp",
  "updatedAt": "ServerTimestamp"
}
```

### 3.3 `wallet_accounts/{userId}` & `wallet_transactions/{txId}` (Firestore)
- `wallet_accounts/{userId}` tracks `addMoneyBalance`, `rewardBalance`, `totalBalance` (`totalBalance == addMoneyBalance + rewardBalance`), withdrawal PIN flag, and masked withdrawal account.
- `wallet_transactions/{txId}` stores every credit/debit event with `receiptId`, `provider`, `trxId`, `senderNumber`, `merchantNumber`, `modeAtSubmission`, `verificationSource`, `adminNote`, `balanceAfter`, `status`, and `createdAt`.
- Every Deposit, Withdrawal, and Wallet Transaction row in the Android app & Web Admin opens a full **Payment Receipt Detail** dialog showing all audit fields.

### 3.4 `auto_payment_records/{provider}_{trxId}` (Firestore) & `/sms_inbox`, `/Auto Pay`, `/auto_payments` (RTDB)
```json
{
  "provider": "upay",
  "trxId": "UPY991201",
  "amount": 200,
  "senderNumber": "019XXXXXXXX",
  "recipientNumber": "017XXXXXXXX",
  "status": "unused | claimed",
  "claimedBy": "",
  "claimedRequestId": ""
}
```

---

## 4. Security Guarantees & Rules

1. **Zero Client Auto-Verify / Balance Spoofing**:
   - Regular users **cannot** create `deposit_requests` with `status != 'pending'` or `autoVerified != false`.
   - Regular users **cannot** increment `wallet_accounts` balances or write `credit` rows to `wallet_transactions` directly (`firestore.rules` permits user-written `wallet_transactions` only for client-side debits `unlock_quiz`, `withdraw_request`, `withdraw_fee` with `direction == 'debit'`).
   - RTDB `/sms_inbox`, `/Auto Pay`, `/auto_payments`, and `/wallet_mirrors/{uid}` are **write-blocked (`false`)** for non-admin clients so students cannot forge SMS payment payloads.
2. **Double-Spend / Replay Prevention**:
   - `submitDepositRequest` rejects any `trxId` already linked to a `"pending"` or `"approved"` deposit request and claims `auto_payment_records` inside an atomic Firestore `runTransaction`.
   - `reviewDepositRequest` checks `reqData.status === "pending"` inside an atomic transaction so concurrent admin clicks cannot double-credit.
3. **Production Deployment**:
   - Deploy Cloud Functions, Firestore rules, and RTDB rules together:
     `firebase deploy --only functions,firestore,database`
