package com.memecommerce.user.port.usecase.general.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.domain.entity.OpenIdProvider.Provider;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.usecase.general.request.PostConfirmRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PostConfirmUserQuery {

  private final String sub;
  private final String email;
  private final String providerName;

  @Builder
  private PostConfirmUserQuery(
      String sub, String email, String providerName){
    ValidationAssert.requireNonBlank("sub", sub);
    ValidationAssert.requireNonBlank("email", email);
    // 현재 카카오만 지원
    if(!providerName.equals("KAKAO"))
      throw new UserCustomException(UserExceptionCode.UNSUPPORTED_PROVIDER);
    this.sub = sub;
    this.email = email;
    this.providerName = providerName;
  }

  public static PostConfirmUserQuery from(PostConfirmRequest request, String providerName){
    return PostConfirmUserQuery.builder()
        .email(request.getEmail())
        .sub(request.getSub())
        .providerName(providerName)
        .build();
  }
}
