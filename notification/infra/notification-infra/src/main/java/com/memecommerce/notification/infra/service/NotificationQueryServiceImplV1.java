package com.memecommerce.notification.infra.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.port.repository.NotificationQueryRepositoryV1;
import com.memecommerce.notification.port.service.NotificationQueryServiceV1;
import java.util.List;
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
  public PageResult<Notification> getMyPage(String sub, PageRequest pageRequest) {
    return notificationQueryRepository.getMyPage(sub, pageRequest);
  }

  @Override
  public List<Notification> getByIdList(List<String> idList) {
    return notificationQueryRepository.findByIdList(idList);
  }
}
