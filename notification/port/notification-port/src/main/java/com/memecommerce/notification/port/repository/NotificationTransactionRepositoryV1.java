package com.memecommerce.notification.port.repository;

import java.time.Instant;

public interface NotificationTransactionRepositoryV1 {
  boolean tryMarkProcessing(String notificationId, Instant now);
  boolean markDeliveredIfProcessing(String notificationId, Instant now);
  boolean markFailedIfProcessing(String notificationId, Instant now);
  boolean markReadIfUnread(String notificationId, Instant now);
  boolean markCancelledIfDeleted(String notificationId, Instant now);
}
