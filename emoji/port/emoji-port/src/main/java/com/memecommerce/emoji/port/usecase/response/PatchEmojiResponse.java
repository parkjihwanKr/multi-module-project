package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiResponse {

  @Builder
  private PatchEmojiResponse(){

  }
  public static PatchEmojiResponse from(PatchEmojiPackTxnResult result){
    return PatchEmojiResponse.builder().build();
  }
}
