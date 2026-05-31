package com.memecommerce.notifcation.port.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.notifcation.domain.entity.Notification;
import java.util.Optional;

public interface NotificationQueryRepositoryV1 {
  Optional<Notification> getById(String id);
  PageResult<Notification> getMyPage(String sub, PageRequest<G> pageRequest);
}
