package com.memecommerce.memeemoji.infra.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.port.repository.MemeEmojiQueryRepositoryV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.usecase.query.GetSummarizedMemeEmojiQuery;
import com.memecommerce.memeemoji.port.usecase.result.GetSummarizedMemeEmojiResult;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiQueryServiceImplV1 implements MemeEmojiQueryServiceV1 {
  private final MemeEmojiQueryRepositoryV1 memeEmojiQueryRepository;

  @Override
  public MemeEmojiPack getById(String id) {
    // 1) MemeEmojiPack ?④굔 議고쉶
    return memeEmojiQueryRepository.findById(id).orElseThrow(
        () -> new MemeEmojiCustomException(MemeEmojiExceptionCode.NOT_FOUND));
  }

  @Override
  public PageResult<GetSummarizedMemeEmojiResult> getSummaries(
      GetSummarizedMemeEmojiQuery query) {
    // 1) ?붿빟 議고쉶 query瑜?洹몃?濡?repository???꾩엫
    return memeEmojiQueryRepository.getSummaries(query);
  }
}
