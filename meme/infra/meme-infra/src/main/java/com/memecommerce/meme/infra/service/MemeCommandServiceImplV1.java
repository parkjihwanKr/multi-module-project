package com.memecommerce.meme.infra.service;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.entity.MemeFactory;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.port.repository.MemeAtomicRepositoryV1;
import com.memecommerce.meme.port.repository.MemeQueryRepositoryV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.request.DeleteMemeRequest;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.meme.port.usecase.response.PatchMemeResponse;
import com.memecommerce.meme.port.usecase.response.SoftDeleteMemeResponse;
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
  public CreateMemeResponse create(CreateMemeRequest request) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) Meme 정의
    Meme meme = memeFactory.of(
        request.getName(), request.getDescription(), request.getSub(), now);

    // 3) 밈 생성
    memeAtomicRepository.create(meme);

    // 4) 밈 반환 - Factory에서 생성된 Meme과 같기에, RETURN_NEW 옵션 미사용
    return CreateMemeResponse.from(meme);
  }

  @Override
  public PatchMemeResponse patch(PatchMemeRequest request) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) 조회 및 검증
    Meme meme = findById(request.getId());
    if (!meme.getOwnerSub().equals(request.getSub()))
      throw new MemeCustomException(MemeExceptionCode.NOT_OWNER);

    // 3) 밈 수정
    PatchMemeCommand command
        = PatchMemeCommand.of(request.getId(), request.getName(), request.getDescription(), now);
    Meme after = memeAtomicRepository.patch(command);

    // 4) 밈 반환 - Factory에서 생성된 Meme과 같기에, RETURN_NEW 옵션 미사용
    return PatchMemeResponse.from(after);
  }

  @Override
  public SoftDeleteMemeResponse softDeleteOrRestore(DeleteMemeRequest request) {
    // 1) 현재 시간 계산
    Instant now = getNow(clock);

    // 2) 조회 및 검증
    boolean isDeleted = request.isFlags();
    Meme meme = findById(request.getId());
    if (!meme.getOwnerSub().equals(request.getSub()))
      throw new MemeCustomException(MemeExceptionCode.NOT_OWNER);
    if (request.isFlags() == meme.getIsDeleted())
      throw new MemeCustomException(MemeExceptionCode.SAME_REQUEST_IS_DELETED);

    // 3) 밈 소프트 딜리트
    DeleteMemeCommand command = DeleteMemeCommand.of(request.getId(), now, isDeleted);
    Meme after = null;
    if (isDeleted) after = memeAtomicRepository.softDelete(command);
    else after = memeAtomicRepository.restore(command);
    return SoftDeleteMemeResponse.from(after);
  }

  private Meme findById(String id){
    return memeQueryRepository.findById(id).orElseThrow(
        ()-> new MemeCustomException(MemeExceptionCode.NOT_FOUND));
  }

  private Instant getNow(Clock clock){
    return Instant.now(clock);
  }
}
