package com.memecommerce.notifcation.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.domain.entity.Notification;

public interface NotificationQueryServiceV1 {
  Notification getById(String id);
  PageResult<Notification> getMyPage(String sub, PageRequest<G> pageRequest);
}
