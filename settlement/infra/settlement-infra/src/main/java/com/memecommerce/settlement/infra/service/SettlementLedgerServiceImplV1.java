package com.memecommerce.settlement.infra.service;

import com.memecommerce.settlement.domain.entity.SettlementPolicyAcceptance;
import com.memecommerce.settlement.domain.entity.SettlementSnapshot;
import com.memecommerce.settlement.infra.repository.SettlementQueryDdbAdapterV1;
import com.memecommerce.settlement.infra.repository.SettlementTxnDdbAdapterV1;
import com.memecommerce.settlement.port.service.SettlementLedgerServiceV1;
import java.time.Instant;
import java.time.YearMonth;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public final class SettlementLedgerServiceImplV1 implements SettlementLedgerServiceV1 {
  private final SettlementQueryDdbAdapterV1 query;
  private final SettlementTxnDdbAdapterV1 transaction;

  public SettlementLedgerServiceImplV1(SettlementQueryDdbAdapterV1 query, SettlementTxnDdbAdapterV1 transaction) {
    this.query = query;
    this.transaction = transaction;
  }

  @Override
  public void accept(SettlementPolicyAcceptance acceptance) {
    transaction.accept(acceptance);
  }

  @Override
  public boolean hasAccepted(String sellerId, String version) {
    return query.hasAccepted(sellerId, version);
  }

  @Override
  public void capture(SettlementSnapshot snapshot, Instant confirmedAt) {
    transaction.storeSnapshot(snapshot);
    if (confirmedAt == null) return;
    var saved = query.loadSnapshot(snapshot.orderId(), snapshot.lineId());
    try {
      transaction.postToLedger(snapshot, saved, confirmedAt);
    } catch (TransactionCanceledException error) {
      if (!query.loadSnapshot(snapshot.orderId(), snapshot.lineId()).containsKey("ledgerKey")) throw error;
    }
  }

  @Override
  public Page list(String sellerId, YearMonth month, String cursor) {
    return query.list(sellerId, month, cursor);
  }

  @Override
  public void recordManualPayout(String sellerId, YearMonth month, String entryId, String reference,
      String administrator, Instant now) {
    var ledger = query.loadLedgerEntry(sellerId, month, entryId);
    if (ledger.isEmpty()) throw new IllegalArgumentException("정산 항목을 찾을 수 없습니다.");
    try {
      transaction.recordManualPayout(sellerId, month, entryId, reference, administrator, now,
          ledger.get("sellerProceeds"));
    } catch (TransactionCanceledException error) {
      var current = query.loadLedgerEntry(sellerId, month, entryId);
      if (!AttributeValue.fromS(reference).equals(current.get("payoutReference"))) throw error;
    }
  }
}
