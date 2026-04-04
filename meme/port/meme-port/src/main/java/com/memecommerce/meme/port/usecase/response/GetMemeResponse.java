package com.memecommerce.meme.port.usecase.response;

import com.memecommerce.meme.domain.entity.Meme;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMemeResponse {

  @Builder
  private GetMemeResponse(){

  }

  public static GetMemeResponse from(Meme meme){
    return GetMemeResponse.builder().build();
  }
}
