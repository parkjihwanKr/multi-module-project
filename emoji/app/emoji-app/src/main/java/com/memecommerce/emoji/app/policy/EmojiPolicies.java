package com.memecommerce.emoji.app.policy;

import com.memecommerce.emoji.app.policy.get.GetEmojiPolicy;
import com.memecommerce.emoji.app.policy.patch.ApproveEmojiPolicy;
import com.memecommerce.emoji.app.policy.patch.PatchEmojiImagePolicy;
import com.memecommerce.emoji.app.policy.patch.PatchEmojiPolicy;
import com.memecommerce.emoji.app.policy.patch.ReplacePrimaryEmojiImagePolicy;
import com.memecommerce.emoji.app.policy.refund.RefundEmojiPolicy;
import com.memecommerce.emoji.app.policy.softdelete.SoftDeleteEmojiPolicy;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiImageFileRequest;
import com.memecommerce.emoji.port.usecase.request.PatchEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.RefundEmojiPackRequest;
import com.memecommerce.emoji.port.usecase.request.ReplacePrimaryEmojiImageRequest;
import com.memecommerce.emoji.port.usecase.request.SoftDeleteEmojiPackRequest;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiPolicies {
  private final PatchEmojiPolicy patch;
  private final PatchEmojiImagePolicy patchImage;
  private final ApproveEmojiPolicy approve;
  private final GetEmojiPolicy get;
  private final SoftDeleteEmojiPolicy softDelete;
  private final ReplacePrimaryEmojiImagePolicy replacePrimaryEmojiImage;
  private final RefundEmojiPolicy refund;
  public void validatePatch(
      PatchEmojiPackRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before){
    patch.validate(request, userFileIdentitySnapshot, before);
  }

  public void validatePatchImage(
      PatchEmojiImageFileRequest request,
      UserFileIdentitySnapshot userFileIdentitySnapshot,
      EmojiPack before){
    patchImage.validate(request, userFileIdentitySnapshot, before);
  }

  public void validatePatchImageCreatedFileSnapshots(List<FileSnapshot> fileSnapshots) {
    patchImage.validateCreatedFileSnapshots(fileSnapshots);
  }

  public void validateApprove(
      ApproveEmojiPackRequest request,
      UserIdentitySnapshot userIdentitySnapshot, EmojiPack before){
    approve.validate(request, userIdentitySnapshot, before);
  }

  public void validateGet(EmojiPack emojiPack, String requesterSub, String requesterRole){
    get.validate(emojiPack, requesterSub, requesterRole);
  }

  public void validateSoftDelete(
      SoftDeleteEmojiPackRequest request, UserIdentitySnapshot userIdentitySnapshot, EmojiPack before){
    softDelete.validate(request, userIdentitySnapshot, before);
  }

  public void validateReplacePrimaryImage(
      ReplacePrimaryEmojiImageRequest request, EmojiPack before) {
    replacePrimaryEmojiImage.validate(request, before);
  }

  public void validateRefund(
      RefundEmojiPackRequest request, EmojiPack before) {
    refund.validate(request, before);
  }
}
