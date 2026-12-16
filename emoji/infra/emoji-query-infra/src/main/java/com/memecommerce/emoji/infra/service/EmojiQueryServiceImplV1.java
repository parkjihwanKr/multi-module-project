package com.memecommerce.emoji.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.repository.EmojiQueryRepositoryImplV2;
import com.memecommerce.emoji.port.service.EmojiQueryServiceV1;
import com.memecommerce.emoji.port.usecase.query.GetEmojiSummaryQuery;
import com.memecommerce.emoji.port.usecase.result.GetSummarizedEmojiResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiQueryServiceImplV1 implements EmojiQueryServiceV1 {

  private final EmojiQueryRepositoryImplV2 emojiQueryRepository;

  @Override
  public EmojiPack getById(String id) {
    return emojiQueryRepository.findById(id).orElseThrow(
        ()-> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND));
  }

  @Override
  public PageResult<GetSummarizedEmojiResult> getSummaryPage(GetEmojiSummaryQuery query) {
    return emojiQueryRepository.getSummaryPage(query);
  }
}
