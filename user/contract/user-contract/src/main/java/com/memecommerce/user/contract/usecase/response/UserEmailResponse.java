package com.memecommerce.user.contract.usecase.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(staticName = "of")
public final class UserEmailResponse {
  private final String status;
  private final String destination;
}
