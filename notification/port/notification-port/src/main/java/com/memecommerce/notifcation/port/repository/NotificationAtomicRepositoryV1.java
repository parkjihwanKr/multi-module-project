package com.memecommerce.notifcation.port.repository;

import com.memecommerce.notifcation.domain.entity.Notification;
import java.util.List;

public interface NotificationAtomicRepositoryV1 {
  void create(Notification notification);
  List<String> deleteBulk(List<String> idList, String sub);
}
