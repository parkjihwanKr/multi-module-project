package com.memecommerce.order.port.service.prepare;

import com.memecommerce.order.contract.queue.QueuedEmojiItemOrder;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;

public interface EmojiItemOrderMessageServiceV1 {
  QueuedEmojiItemOrder readMessage(String messageBody);
  PrepareOrderLineRequest toRequest(QueuedEmojiItemOrder order);
}
