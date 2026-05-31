package com.memecommerce.notification.infra.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.domain.entity.Notification;
import com.memecommerce.notifcation.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notifcation.port.service.NotificationQueryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationQueryServiceImplV1 implements NotificationQueryServiceV1 {
  private final NotificationQueryRepositoryV1 notificationQueryRepository;

  @Override
  public Notification getById(String id) {
    // 1) 알림 단건 조회
    return notificationQueryRepository.getById(id).orElse(null);
  }

  @Override
  public PageResult<Notification> getMyPage(String sub, PageRequest<G> pageRequest) {
    return notificationQueryRepository.getMyPage(sub, pageRequest);
  }
}
