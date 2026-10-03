package com.memecommerce.user.contract.app;

import com.memecommerce.user.contract.usecase.message.UserConsumerEventQueueMessage;

public interface UserConsumerEventApplicationServiceV1 {
  void consume(UserConsumerEventQueueMessage message);
}
