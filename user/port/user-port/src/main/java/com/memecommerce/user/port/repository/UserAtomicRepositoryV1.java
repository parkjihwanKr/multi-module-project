package com.memecommerce.user.port.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserOutbox;
import com.memecommerce.user.port.usecase.command.PatchUserCommand;
import com.memecommerce.user.port.usecase.command.PatchUserRoleCommand;
import java.time.Instant;

public interface UserAtomicRepositoryV1 {
  void create(User user);
  User updateLastLoginAt(String sub, Instant now);
  User patch(PatchUserCommand command, Instant now);
  User patchWithOutbox(PatchUserCommand command, UserOutbox outbox, Instant now);
  User patchRole(PatchUserRoleCommand command, Instant now);
  void softDelete(String sub, Instant now);
  void restore(String sub, Instant now);
}
