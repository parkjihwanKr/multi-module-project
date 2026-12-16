package com.memecommerce.user.port.stream.event.service;

import com.memecommerce.user.port.stream.event.usecase.command.PublishUserStreamEventToQueueCommand;

public interface UserStreamEventServiceV1 {
  void publishToQueue(PublishUserStreamEventToQueueCommand command);
}
