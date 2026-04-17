package com.memecommerce.notifcation.port.repository;

import com.memecommerce.notifcation.domain.entity.Notification;

public interface NotificationAtomicRepositoryV1 {
  void create(Notification notification);
}
