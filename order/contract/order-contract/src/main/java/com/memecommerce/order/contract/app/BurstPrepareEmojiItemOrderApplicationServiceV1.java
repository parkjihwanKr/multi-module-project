package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.contract.usecase.request.ConsumeEmojiItemOrderRequest;

public interface BurstPrepareEmojiItemOrderApplicationServiceV1
    extends EnqueueEmojiItemOrderUseCase, GetEmojiItemOrderStatusUseCase {
  default void recoverPendingPublishes() {}
  void consume(ConsumeEmojiItemOrderRequest request);
  PrepareOrderLineResponse prepare(PrepareOrderLineRequest request);
}
