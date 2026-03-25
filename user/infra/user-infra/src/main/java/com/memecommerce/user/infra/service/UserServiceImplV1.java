package com.memecommerce.user.infra.service;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.usecase.general.query.PatchUserQuery;
import com.memecommerce.user.port.usecase.general.query.PostConfirmUserQuery;
import com.memecommerce.user.port.usecase.general.request.PatchUserRequest;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import com.memecommerce.user.port.usecase.general.result.UserResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserServiceImplV1 implements UserServiceV1 {
  private final Clock clock;
  private final UserFactory userFactory;
  private final UserQueryRepositoryV1 userCrudRepository;
  private final UserAtomicRepositoryV1 userAtomicRepository;

  @Override
  public UserResult getUserInfo(String sub){
    User user = userCrudRepository.findBySub(sub)
        .orElseThrow(()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserResult.from(user);
  }

  @Override
  public void touchLastLogin(String sub) {
    User user = findBySub(sub);
    userAtomicRepository.updateLastLoginAt(user);
  }

  @Override
  public UserResult patchMyInfo(PatchUserRequest request) {
    // 1) Query 구성
    Instant now = Instant.now(clock);
    PatchUserQuery query = PatchUserQuery.from(request, now);

    // 2) User 수정 및 반환
    User user = userAtomicRepository.patch(query);
    return UserResult.from(user);
  }

  @Override
  public String getNickname(String sub) {
    return userCrudRepository.getNicknameBySubOrThrow(sub);
  }

  @Override
  public User requestPatchRoleAndReturn(String sub, String requestRole) {
    return userAtomicRepository.patchRoleAndReturn(sub, requestRole);
  }

  @Override
  public void validateUserOrThrow(String sub) {
    userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public User postConfirmAndReturn(PostConfirmRequest request, String providerName) {
    Instant now = Instant.now(clock);
    PostConfirmUserQuery query = PostConfirmUserQuery.from(request, providerName);

    User user = userFactory.draft(
        query.getSub(), query.getEmail(), query.getProviderName(), now);
    userAtomicRepository.save(user);
    return user;
  }

  @Override
  public User findBySub(String sub) {
    return userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }
}
