package com.memecommerce.user.infra.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.entity.UserOutbox;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.ddb.factory.UserFactory;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.command.PatchUserCommand;
import com.memecommerce.user.port.usecase.command.PatchUserRoleCommand;
import com.memecommerce.user.port.usecase.command.PostConfirmUserCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

// 테스트1
@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1 {
  private final Clock clock;
  private final UserFactory userFactory;
  private final UserQueryRepositoryV1 queryRepository;
  private final UserAtomicRepositoryV1 atomicRepository;

  @Override
  public User get(String sub){
    return queryRepository.findBySub(sub)
        .orElseThrow(()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public User touchLastLogin(String sub) {
    Instant now = Instant.now(clock);
    return atomicRepository.updateLastLoginAt(sub, now);
  }

  @Override
  public String getNickname(String sub) {
    return queryRepository.getNicknameBySubOrThrow(sub);
  }

  @Override
  public User patchRole(PatchUserRoleCommand command) {
    Instant now = Instant.now(clock);
    return atomicRepository.patchRole(command, now);
  }

  @Override
  public void validateUserOrThrow(String sub) {
    queryRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public User postConfirm(PostConfirmUserCommand command) {
    var existingUser = queryRepository.findBySub(command.getSub());
    if (existingUser.isPresent()) {
      return existingUser.get();
    }

    Instant now = Instant.now(clock);

    User user = userFactory.draft(
        command.getSub(),
        command.getEmail(),
        command.getProviderName(),
        command.getNickname(),
        command.getName(),
        command.getGender(),
        command.getPhoneNumber(),
        command.getAddress(),
        now);
    atomicRepository.create(user);
    return user;
  }

  @Override
  public User findBySub(String sub) {
    return queryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public boolean isNicknameAvailable(String nickname) {
    return queryRepository.isNicknameAvailable(nickname);
  }

  @Override
  public User patch(PatchUserCommand command) {
    Instant now = Instant.now(clock);
    return atomicRepository.patch(command, now);
  }

  @Override
  public User patchWithNicknameOutbox(PatchUserCommand command, User before) {
    Instant now = Instant.now(clock);
    UserOutbox outbox = UserOutbox.patchNickname(
        before.getId(), before.getSub(), before.getPubId(), command.getNickname(), now);
    return atomicRepository.patchWithOutbox(command, outbox, now);
  }

  @Override
  public void softDelete(String sub){
    Instant now = Instant.now(clock);
    atomicRepository.softDelete(sub, now);
  }

  @Override
  public void restore(String sub){
    Instant now = Instant.now(clock);
    atomicRepository.restore(sub, now);
  }

}
