package com.memecommerce.user.port.consumer.event.usecase.command;

public record UserConsumerEventCommandQueueMessage(
    String eventType,
    String outboxId,
    String userId,
    String userSub,
    String pubId,
    String ownerNickname
) {
  public static UserConsumerEventCommandQueueMessage of(
      String eventType,
      String outboxId,
      String userId,
      String userSub,
      String pubId,
      String ownerNickname) {
    if (eventType == null
        || outboxId == null
        || userId == null
        || userSub == null) {
      throw new IllegalArgumentException("message fields must not be null");
    }

    return new UserConsumerEventCommandQueueMessage(
        eventType,
        outboxId,
        userId,
        userSub,
        pubId,
        ownerNickname);
  }
}
