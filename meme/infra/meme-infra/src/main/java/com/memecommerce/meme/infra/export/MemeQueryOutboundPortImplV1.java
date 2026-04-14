package com.memecommerce.meme.infra.export;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeQueryOutboundPortImplV1 implements MemeQueryOutboundPortV1 {

  private final MemeQueryRepositoryV1 memeQueryRepository;
  @Override
  public MemeSnapshot getById(String id) {
    Meme meme = memeQueryRepository.findById(id).orElseThrow(
        ()-> new MemeCustomException(MemeExceptionCode.NOT_FOUND));
    return MemeSnapshot.from(meme);
  }
}
