package com.memecommerce.order.port.usecase.snapshot;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderSummary;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderSummaryHistorySnapshot {
  private final OrderSummarySnapshot summary;
  private final List<OrderHistorySummarySnapshot> histories;

  @Builder
  private OrderSummaryHistorySnapshot(
      OrderSummarySnapshot summary,
      List<OrderHistorySummarySnapshot> histories) {
    this.summary = summary == null ? OrderSummarySnapshot.empty() : summary;
    this.histories = histories == null ? List.of() : List.copyOf(histories);
  }

  public static OrderSummaryHistorySnapshot of(
      OrderSummary summary,
      List<OrderHistorySummary> histories) {
    List<OrderHistorySummarySnapshot> historySnapshots =
        histories == null
            ? List.of()
            : histories.stream()
                .map(OrderHistorySummarySnapshot::from)
                .toList();

    return OrderSummaryHistorySnapshot.builder()
        .summary(OrderSummarySnapshot.from(summary))
        .histories(historySnapshots)
        .build();
  }
}
