package com.memecommerce.meme.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.meme.port.service.MemeQueryServiceV1;
import com.memecommerce.meme.port.usecase.command.CreateMemeCommand;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;
import com.memecommerce.meme.port.usecase.query.GetMemeListQuery;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.request.DeleteMemeRequest;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.meme.port.usecase.response.GetMemeListResponse;
import com.memecommerce.meme.port.usecase.response.GetMemeResponse;
import com.memecommerce.meme.port.usecase.response.PatchMemeResponse;
import com.memecommerce.meme.port.usecase.response.SoftDeleteMemeResponse;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeApplicationServiceImplV1 implements MemeApplicationServiceV1 {
  private final MemeQueryServiceV1 memeQueryService;
  private final MemeCommandServiceV1 memeCommandService;

  // 외부 BC
  private final UserQueryOutboundPortV1 userOutboundPort;

  @Override
  public GetMemeResponse get(String id) {
    // 1) 밈 조회
    Meme meme = memeQueryService.get(id);

    // 2) 응답 반환
    return GetMemeResponse.from(meme);
  }

  @Override
  public PageResult<GetMemeListResponse> findList(GetMemeListRequest request) {
    // 1) Query 생성
      GetMemeListQuery query = GetMemeListQuery.of(
          request.getStatus(),
          request.getOrder(),
          request.getPageRequest(),
          request.getAllowDerivative(),
          request.getAllowCommercialUse());

    // 2) 인프라에 PageResult 요청
    PageResult<Meme> pageResult = memeQueryService.findList(query);

    // 3) 응답 반환
    return pageResult.mapItems(GetMemeListResponse::from);
  }

  @Override
  public CreateMemeResponse create(CreateMemeRequest request){
    // 1) 유효한 사람의 닉네임 조회
    String ownerNickname = userOutboundPort.getNickname(request.getSub());

    // 2) 밈 생성
    Meme meme = memeCommandService.create(
        CreateMemeCommand.of(
            request.getName(), request.getDescription(), ownerNickname,
            request.isAllowDerivative(), request.isAllowCommercialUse()));

    // 3) 응답 반환
    return CreateMemeResponse.from(meme);
  }

  @Override
  public PatchMemeResponse patch(PatchMemeRequest request){
    // 1) 소유자 검증
    userOutboundPort.validateUserOrThrow(request.getSub());

    // 2) 조회 및 검증
    Meme meme = memeQueryService.get(request.getId());

    // 3) 밈 수정
    PatchMemeCommand command
        = PatchMemeCommand.of(
            meme.getId(), meme.getVer(), request.getName(), request.getDescription());
    Meme after = memeCommandService.patch(command);

    // 4) 응답 반환
    return PatchMemeResponse.from(after);
  }

  @Override
  public SoftDeleteMemeResponse softDeleteOrRestore(DeleteMemeRequest request){
    // 1) 밈 조회
    boolean isDeleted = request.isFlags();
    Meme meme = memeQueryService.get(request.getId());

    // 2) 밈 검증
    if (request.isFlags() == meme.getIsDeleted())
      throw new MemeCustomException(MemeExceptionCode.SAME_REQUEST_IS_DELETED);

    // 3) 밈 소프트 딜리트 요청
    DeleteMemeCommand command = DeleteMemeCommand.of(request.getId(), meme.getVer(), isDeleted);
    Meme after = memeCommandService.softDeleteOrRestore(command);
    return SoftDeleteMemeResponse.from(after);
  }

  @Override
  public void checkDuplicateName(String name) {
    memeQueryService.assertNameNotDuplicated(name);
  }
}
