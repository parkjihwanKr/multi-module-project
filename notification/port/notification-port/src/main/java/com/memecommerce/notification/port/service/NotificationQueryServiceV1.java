package com.memecommerce.notification.port.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notification.domain.entity.Notification;
import java.util.List;

public interface NotificationQueryServiceV1 {
  Notification getById(String id);
  PageResult<Notification> getMyPage(String sub, PageRequest pageRequest);
  List<Notification> getByIdList(List<String> idList);
}
