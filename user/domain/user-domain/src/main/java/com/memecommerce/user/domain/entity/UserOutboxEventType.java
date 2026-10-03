package com.memecommerce.user.domain.entity;

/** User 변경 후 비동기 처리 대상으로 전달하는 이벤트 유형. */
public enum UserOutboxEventType {
  TOUCH_LOGIN,
  PATCH_NICKNAME,
  SOFT_DELETE;
}
