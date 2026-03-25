package com.memecommerce.session.port.usecase.query;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteSessionQuery {
  private final String sub;
  private final String sessionType;

  @Builder
  private DeleteSessionQuery(String sub, String sessionType){
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonBlank("sessionType", sessionType);

    this.sub = sub;
    this.sessionType = sessionType;
  }

  public static DeleteSessionQuery of(String sub, String sessionType){
    return DeleteSessionQuery.builder()
        .sub(sub)
        .sessionType(sessionType)
        .build();
  }
}
