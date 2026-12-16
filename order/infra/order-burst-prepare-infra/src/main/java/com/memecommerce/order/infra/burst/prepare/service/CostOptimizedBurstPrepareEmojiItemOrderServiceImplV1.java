package com.memecommerce.order.infra.burst.prepare.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.ddb.mapper.OrderLinesCommandMapper;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.port.burst.prepare.BurstPrepareEmojiItemOrderServiceV1;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CostOptimizedBurstPrepareEmojiItemOrderServiceImplV1 implements BurstPrepareEmojiItemOrderServiceV1 {
  private final OrderLineDdbAdapterV1 adapter;
  private final OrderFactory factory;
  private final Clock clock;

  @Override
  public Optional<Order> get(String id) {
    return adapter.get(id);
  }

  @Override
  public Order prepare(PrepareOrderLinesCommand command) {
    try {
      return adapter.prepare(factory.prepared(OrderLinesCommandMapper.toDraft(command), clock.instant()), List.of());
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("이모지 아이템 주문 저장에 실패했습니다.", exception);
    }
  }
}
