package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.ConsumeEmojiItemOrderRequest;

/** 비용 절감형 경로의 DLQ 결과 대조 계약. */
public interface CostOptimizedBurstEmojiItemOrderApplicationServiceV1
    extends BurstPrepareEmojiItemOrderApplicationServiceV1 {
  void reconcileDeadLetter(ConsumeEmojiItemOrderRequest request);
}
