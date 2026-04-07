package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryServiceImplV1 implements MemeEmojiQueryServiceV1 {
  private final MemeEmojiQueryRepositoryV1 memeEmojiQueryRepository;
}
