package com.memecommerce.notification.port.repository;

import com.memecommerce.notification.domain.entity.Notification;
import java.util.List;

public interface NotificationAtomicRepositoryV1 {
  void create(Notification notification);
  List<String> deleteBulk(List<String> idList, String sub);
}
