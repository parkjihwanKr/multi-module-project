package com.memecommerce.settlement.contract.usecase.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public record SettlementPageResponse(List<Item> items, Summary summary, String nextCursor) {
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Item(String sk, String orderId, String productId, String policyVersion, String ratePercent,
      String saleAmount, String commission, String sellerProceeds, String confirmedAt, String payoutStatus, String paidAt) {}

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Summary(String sk, String saleAmount, String commission, String sellerProceeds,
      String pendingAmount, String paidAmount) {}
}
