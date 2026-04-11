package com.memecommerce.memeemoji.policy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class MemeEmojiPoliciesImplV1 implements MemeEmojiPolicies {
  private final GetMemeEmojiPolicy get;

  @Override
  public GetMemeEmojiPolicy get(){
    return get;
  }
}