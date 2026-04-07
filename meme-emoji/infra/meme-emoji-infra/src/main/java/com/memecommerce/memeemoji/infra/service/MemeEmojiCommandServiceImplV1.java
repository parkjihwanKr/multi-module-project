package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.memeemoji.domain.factory.MemeEmojiFactory;
import com.memecommerce.memeemoji.repository.MemeEmojiAtomicRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiCommandServiceV1;
import java.time.Clock;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiCommandServiceImplV1 implements MemeEmojiCommandServiceV1 {
  private final Clock clock;
  private final MemeEmojiFactory memeEmojiFactory;
  private final MemeEmojiAtomicRepositoryV1 memeEmojiAtomicRepository;

}
