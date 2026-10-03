package com.memecommerce.user.app;

import com.memecommerce.user.port.stream.event.service.UserStreamEventServiceV1;
import com.memecommerce.user.port.stream.event.usecase.command.PublishUserStreamEventToQueueCommand;
import java.util.Objects;

/** ����� Stream �̺�Ʈ ������ �����Ѵ�. */
public final class UserEventApplicationServiceImplV1 {
  private final UserStreamEventServiceV1 streamEventService;

  public UserEventApplicationServiceImplV1(UserStreamEventServiceV1 streamEventService) {
    this.streamEventService = Objects.requireNonNull(streamEventService);
  }

  public void publishUserStreamEvent(PublishUserStreamEventToQueueCommand command) {
    Objects.requireNonNull(command, "command");
    if (command.getMessages().isEmpty()) return;
    streamEventService.publishToQueue(command);
  }
}
