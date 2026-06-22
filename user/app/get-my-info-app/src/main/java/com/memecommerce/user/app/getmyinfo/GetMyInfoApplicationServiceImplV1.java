package com.memecommerce.user.app.getmyinfo;

import com.memecommerce.user.contract.app.GetMyInfoApplicationServiceV1;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.export.repository.UserQueryRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetMyInfoApplicationServiceImplV1 implements GetMyInfoApplicationServiceV1 {
  private final UserQueryRepositoryV1 userQueryRepository;

  @Override
  public GetUserResponse get(String sub) {
    return userQueryRepository.findBySub(sub)
        .map(GetUserResponse::from)
        .orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }
}
