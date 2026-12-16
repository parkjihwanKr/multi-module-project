package com.memecommerce.emoji.infra.service;

import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.repository.EmojiPackLookupDdbAdapterV1;
import com.memecommerce.emoji.port.service.EmojiCrudPackReaderV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class EmojiCrudPackReaderImplV1 implements EmojiCrudPackReaderV1 {
  private final EmojiPackLookupDdbAdapterV1 adapter;

  @Override
  public EmojiPack getById(String id) {
    return adapter.findById(id).orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND));
  }
}
