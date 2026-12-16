package com.memecommerce.user.port.consumer.event.service;

import com.memecommerce.user.port.consumer.event.usecase.command.UserConsumerEventCommandQueueMessage;

public interface UserConsumerEventServiceV1 {
  void touchLogin(UserConsumerEventCommandQueueMessage command);
}
