package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryServiceImplV1 implements MemeEmojiQueryServiceV1 {
  private final MemeEmojiQueryRepositoryV1 memeEmojiQueryRepository;

  @Override
  public MemeEmoji getById(String id) {
    return memeEmojiQueryRepository.findById(id).orElseThrow(
        () -> new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND));
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResult> getSummaries(
      GetSummarizedMemeEmojiQuery query) {
    return memeEmojiQueryRepository.getSummaries(query);
  }
}
