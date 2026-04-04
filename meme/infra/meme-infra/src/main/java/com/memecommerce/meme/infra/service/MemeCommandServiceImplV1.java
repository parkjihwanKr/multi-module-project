package com.memecommerce.meme.infra.service;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeFactory;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.port.repository.MemeAtomicRepositoryV1;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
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
  private final MemeFactory memeFactory;
  private final MemeQueryRepositoryV1 memeQueryRepository;
  private final MemeAtomicRepositoryV1 memeAtomicRepository;

  @Override
  public Meme create(CreateMemeCommand command) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) Meme 정의
    Meme meme = memeFactory.of(
        command.getName(), command.getDescription(), command.getSub(), now);

    // 3) 밈 생성
    memeAtomicRepository.create(meme);

    // 4) 메모리에 저장된 Meme 반환
    return meme;
  }

  @Override
  public Meme patch(PatchMemeCommand command) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) 반환
    return memeAtomicRepository.patch(command, now);
  }

  @Override
  public Meme softDeleteOrRestore(DeleteMemeCommand command) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) 밈 소프트 딜리트
    return command.isFlags()
        ? memeAtomicRepository.softDelete(command, now) : memeAtomicRepository.restore(command, now);
  }

  private Meme findById(String id){
    return memeQueryRepository.findById(id).orElseThrow(
        ()-> new MemeCustomException(MemeExceptionCode.NOT_FOUND));
  }

  private Instant getNow(Clock clock){
    return Instant.now(clock);
  }
}
