package com.memecommerce.user.port.repository;

public interface UserEmailRepositoryV1 {
  void updateVerifiedEmail(com.memecommerce.user.port.usecase.command.UpdateVerifiedUserEmailCommand command);
}
