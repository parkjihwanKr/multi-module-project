package com.memecommerce.order.contract.queue;

public record QueuedEmojiItemOrder(
    String requestId, String orderedSub, String emojiItemId, String targetType, String requestBody) {
  public static QueuedEmojiItemOrder of(
      String requestId, String orderedSub, String emojiItemId, String targetType, String requestBody) {
    return new QueuedEmojiItemOrder(requestId, orderedSub, emojiItemId, targetType, requestBody);
  }

  public String emojiItemKey() { return targetType + ":" + emojiItemId; }
}
