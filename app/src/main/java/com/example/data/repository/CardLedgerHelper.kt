package com.example.data.repository

import com.example.data.local.entity.TransactionEntity
import com.example.data.model.TransactionType
import kotlin.math.abs
import kotlin.math.round

/**
 * Single shared ledger math helper for account balance mutations and credit card balances.
 *
 * Conventions (matching WalletRepository & FinancialIntegrityValidator):
 * - A positive account balance means available funds / credit surplus on a card.
 * - A negative account balance means owed debt on a credit card (or overdraft).
 * - EXPENSE / LEND debit `accountId` by `tx.amount` (so positive EXPENSE increases card debt;
 *   negative EXPENSE reversal reduces debt).
 * - INCOME / BORROW credit `accountId` by `tx.amount` (reducing card debt / recording refund).
 * - TRANSFER / CC_PAYMENT debit `accountId` and credit `toAccountId` by `tx.amount`
 *   (self-transfers net to 0.0).
 *
 * Billing-cycle statement/payment allocation stays strictly separate in
 * `AccountDetailAnalytics.reconcileCreditCardLedger(...)`, which reads these same
 * signed balance rules without double-counting mutation deltas.
 */
object CardLedgerHelper {
    const val LEDGER_EPSILON = 0.0001

    fun normalizeMoney(value: Double): Double {
        if (!value.isFinite()) return 0.0
        val rounded = round(value * 100.0) / 100.0
        return if (abs(rounded) < LEDGER_EPSILON) 0.0 else rounded
    }

    /**
     * Exact signed balance delta that [tx] contributes to [accountId].
     */
    fun computeSignedTxDelta(tx: TransactionEntity, accountId: String): Double {
        if (accountId.isBlank() || !tx.amount.isFinite()) return 0.0
        var delta = 0.0
        if (tx.accountId == accountId) {
            when (tx.type) {
                TransactionType.EXPENSE,
                TransactionType.LEND,
                TransactionType.TRANSFER,
                TransactionType.CC_PAYMENT -> delta -= tx.amount
                TransactionType.INCOME,
                TransactionType.BORROW -> delta += tx.amount
            }
        }
        if (tx.toAccountId == accountId &&
            (tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT)
        ) {
            delta += tx.amount
        }
        return normalizeMoney(delta)
    }

    /**
     * Per-account balance deltas for a single transaction.
     */
    fun computeTxAccountDeltas(tx: TransactionEntity): Map<String, Double> {
        val deltas = linkedMapOf<String, Double>()
        val ids = linkedSetOf<String>()
        if (tx.accountId.isNotBlank()) ids.add(tx.accountId)
        val toId = tx.toAccountId
        if (!toId.isNullOrBlank()) ids.add(toId)

        for (id in ids) {
            val d = computeSignedTxDelta(tx, id)
            if (abs(d) >= LEDGER_EPSILON) {
                deltas[id] = d
            }
        }
        return deltas
    }

    /**
     * Computes exact net per-account deltas for create, edit, type toggle, wallet move, or delete.
     * Strictly reverses [oldTx]'s delta BEFORE applying [newTx]'s delta.
     */
    fun computeMutationDeltas(
        oldTx: TransactionEntity?,
        newTx: TransactionEntity?
    ): Map<String, Double> {
        val net = linkedMapOf<String, Double>()

        if (oldTx != null) {
            for ((accountId, oldDelta) in computeTxAccountDeltas(oldTx)) {
                val updated = normalizeMoney((net[accountId] ?: 0.0) - oldDelta)
                net[accountId] = updated
            }
        }

        if (newTx != null) {
            for ((accountId, newDelta) in computeTxAccountDeltas(newTx)) {
                val updated = normalizeMoney((net[accountId] ?: 0.0) + newDelta)
                net[accountId] = updated
            }
        }

        return net.filterValues { abs(it) >= LEDGER_EPSILON }
    }

    /**
     * Canonical credit card outstanding debt: strictly non-negative.
     * Positive balance (overpayment / refund surplus) returns 0.0 — never treated as debt.
     */
    fun computeCreditCardOutstanding(balance: Double): Double {
        if (!balance.isFinite()) return 0.0
        return if (balance < -LEDGER_EPSILON) normalizeMoney(abs(balance)) else 0.0
    }

    /**
     * Canonical credit card credit surplus (overpayment / excess refund balance).
     */
    fun computeCreditCardSurplus(balance: Double): Double {
        if (!balance.isFinite()) return 0.0
        return if (balance > LEDGER_EPSILON) normalizeMoney(balance) else 0.0
    }
}
