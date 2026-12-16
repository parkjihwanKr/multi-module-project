package com.memecommerce.order.infra.burst.prepare.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.ddb.mapper.OrderLinesCommandMapper;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.port.burst.prepare.BurstPrepareProductOrderServiceV1;
import com.memecommerce.order.port.burst.prepare.command.PrepareBurstProductOrderCommand;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class BurstPrepareProductOrderServiceImplV1 implements BurstPrepareProductOrderServiceV1 {
  private final OrderLineDdbAdapterV1 adapter;
  private final OrderFactory factory;
  private final Clock clock;

  @Override
  public void validateCampaign(String campaignId) {
    adapter.validateCampaign(campaignId);
  }

  @Override
  public Optional<Order> get(String id) {
    return adapter.get(id);
  }

  @Override
  public Order prepare(PrepareBurstProductOrderCommand command) {
    try {
      Order order = factory.prepared(
          OrderLinesCommandMapper.toDraft(
              command.order()),
              clock.instant())
          .toBuilder()
          .storageScope("BURST")
          .campaignId(command.campaignId())
          .build();
      return adapter.prepareBurst(order, command.maxOrdersPerBuyer(), command.writes());
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 저장에 실패했습니다.", exception);
    }
  }
}
