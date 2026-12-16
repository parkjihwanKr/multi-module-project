package com.memecommerce.user.contract.usecase.message;

/** 사용자 outbox 이벤트를 소비자 Lambda에 전달하는 SQS 메시지 계약. */
public record UserConsumerEventQueueMessage(
    String eventType,
    String outboxId,
    String userId,
    String userSub,
    String pubId,
    String ownerNickname
) {
  public static UserConsumerEventQueueMessage of(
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

    return new UserConsumerEventQueueMessage(
        eventType,
        outboxId,
        userId,
        userSub,
        pubId,
        ownerNickname);
  }
}
