package com.memecommerce.user.port.stream.event.usecase.message;

public record UserStreamEventQueueMessage(
    String eventType,
    String outboxId,
    String userId,
    String userSub,
    String pubId,
    String ownerNickname
) {
  public static UserStreamEventQueueMessage of(
      String eventType,
      String outboxId,
      String userId,
      String userSub,
      String pubId,
      String ownerNickname) {
    return new UserStreamEventQueueMessage(
        eventType,
        outboxId,
        userId,
        userSub,
        pubId,
        ownerNickname);
  }
}
