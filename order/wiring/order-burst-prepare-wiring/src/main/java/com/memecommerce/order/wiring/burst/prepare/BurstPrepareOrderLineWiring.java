package com.memecommerce.order.wiring.burst.prepare;

import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.EnqueueEmojiItemOrderUseCase;
import com.memecommerce.order.contract.app.GetEmojiItemOrderStatusUseCase;

public final class BurstPrepareOrderLineWiring {
  private BurstPrepareOrderLineWiring() {}

  public static BurstPrepareProductOrderApplicationServiceV1 productOrders() {
    return System.getenv("ORDER_PREPARE_QUEUE_TABLE") == null
        ? null : BurstPrepareProductOrderWiring.applicationService();
  }

  public static EnqueueEmojiItemOrderUseCase emojiIntake() {
    if (System.getenv("EMOJI_ITEM_ORDER_QUEUE_TABLE") == null) {
      return null;
    }
    return useCostOptimizedEmojiOrders()
        ? CostOptimizedBurstPrepareEmojiItemOrderWiring.enqueueService()
        : BurstPrepareEmojiItemOrderWiring.enqueueService();
  }

  public static GetEmojiItemOrderStatusUseCase emojiStatus() {
    if (System.getenv("EMOJI_ITEM_ORDER_QUEUE_TABLE") == null) {
      return null;
    }
    return useCostOptimizedEmojiOrders()
        ? CostOptimizedBurstPrepareEmojiItemOrderWiring.statusQuery()
        : BurstPrepareEmojiItemOrderWiring.statusQuery();
  }

  private static boolean useCostOptimizedEmojiOrders() {
    return Boolean.parseBoolean(System.getenv("USE_COST_OPTIMIZED_EMOJI_ORDER"));
  }
}
