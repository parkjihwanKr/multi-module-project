package com.memecommerce.user.infra.consumer.event.service;

import com.memecommerce.user.infra.consumer.event.repository.UserConsumerEventDdbAdapterV1;
import com.memecommerce.user.port.consumer.event.service.UserConsumerEventServiceV1;
import com.memecommerce.user.port.consumer.event.usecase.command.UserConsumerEventCommandQueueMessage;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserConsumerEventServiceImplV1 implements UserConsumerEventServiceV1 {
  private final Clock clock;
  private final UserConsumerEventDdbAdapterV1 adapter;

  @Override
  public void touchLogin(UserConsumerEventCommandQueueMessage command) {
    if (command == null) {
      throw new IllegalArgumentException("command is required");
    }

    adapter.touchLogin(command.userSub(), getNow());
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
