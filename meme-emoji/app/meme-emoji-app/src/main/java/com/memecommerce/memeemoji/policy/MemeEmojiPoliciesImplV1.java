package com.memecommerce.memeemoji.policy;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiPoliciesImplV1 implements MemeEmojiPolicies {
  private final CreateMemeEmojiDraftPolicy createDraft;
  private final ApproveMemeEmojiDraftPolicy approveDraft;
  private final RejectMemeEmojiDraftPolicy rejectDraft;
  private final CreateMemeEmojiPolicy create;
  private final ApproveMemeEmojiFinalPolicy approveFinal;
  private final RejectMemeEmojiFinalPolicy rejectFinal;
  private final GetMemeEmojiPolicy get;
  private final ModerateMemeEmojiDraftPolicy moderateDraft;
  private final PatchMemeEmojiPolicy patch;
  private final SoftDeleteMemeEmojiPolicy softDelete;

  @Override
  public CreateMemeEmojiDraftPolicy createDraft() {
    return createDraft;
  }

  @Override
  public ApproveMemeEmojiDraftPolicy approveDraft() {
    return approveDraft;
  }

  @Override
  public RejectMemeEmojiDraftPolicy rejectDraft() {
    return rejectDraft;
  }

  @Override
  public CreateMemeEmojiPolicy create() {
    return create;
  }

  @Override
  public ApproveMemeEmojiFinalPolicy approveFinal() {
    return approveFinal;
  }

  @Override
  public RejectMemeEmojiFinalPolicy rejectFinal() {
    return rejectFinal;
  }

  @Override
  public GetMemeEmojiPolicy get() {
    return get;
  }

  @Override
  public ModerateMemeEmojiDraftPolicy moderateDraft() {
    return moderateDraft;
  }

  @Override
  public PatchMemeEmojiPolicy patch() {
    return patch;
  }

  @Override
  public SoftDeleteMemeEmojiPolicy softDelete() {
    return softDelete;
  }
}
