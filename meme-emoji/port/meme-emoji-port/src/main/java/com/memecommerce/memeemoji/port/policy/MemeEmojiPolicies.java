package com.memecommerce.memeemoji.port.policy;

public interface MemeEmojiPolicies {
  CreateMemeEmojiDraftPolicy createDraft();
  ApproveMemeEmojiDraftPolicy approveDraft();
  RejectMemeEmojiDraftPolicy rejectDraft();
  CreateMemeEmojiPolicy create();
  ApproveMemeEmojiFinalPolicy approveFinal();
  RejectMemeEmojiFinalPolicy rejectFinal();
  GetMemeEmojiPolicy get();
  ModerateMemeEmojiDraftPolicy moderateDraft();
  PatchMemeEmojiPolicy patch();
  SoftDeleteMemeEmojiPolicy softDelete();
  ConfirmPaymentPolicy confirmPayment();
}
