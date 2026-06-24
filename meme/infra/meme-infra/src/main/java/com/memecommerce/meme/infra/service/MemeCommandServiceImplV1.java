package com.memecommerce.meme.infra.service;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.factory.MemeFactoryV2;
import com.memecommerce.meme.port.repository.MemeAtomicRepositoryV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.meme.port.usecase.command.CreateMemeCommand;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeCommandServiceImplV1 implements MemeCommandServiceV1 {

  private final Clock clock;
  private final MemeFactoryV2 memeFactory;
  private final MemeAtomicRepositoryV1 memeAtomicRepository;

  @Override
  public Meme create(CreateMemeCommand command) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) Meme 생성
    Meme meme =
        memeFactory.create(
            command.getName(),
            command.getDescription(),
            command.isAllowDerivative(),
            command.isAllowCommercialUse(),
            now);

    // 3) 밈 생성
    memeAtomicRepository.create(meme);

    // 4) 생성된 Meme 반환
    return meme;
  }

  @Override
  public Meme patch(PatchMemeCommand command) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) 밈 수정
    return memeAtomicRepository.patch(command, now);
  }

  @Override
  public Meme softDeleteOrRestore(DeleteMemeCommand command) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) 삭제 또는 복원
    return command.isFlags()
        ? memeAtomicRepository.softDelete(command, now)
        : memeAtomicRepository.restore(command, now);
  }

  private Instant getNow(Clock clock) {
    return Instant.now(clock);
  }
}