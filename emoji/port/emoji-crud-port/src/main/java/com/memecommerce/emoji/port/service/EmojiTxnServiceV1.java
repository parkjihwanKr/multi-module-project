package com.memecommerce.emoji.port.service;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackImageCommand;
import com.memecommerce.emoji.port.usecase.command.PatchEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.command.RefundEmojiCommand;
import com.memecommerce.emoji.port.usecase.command.ReplacePrimaryEmojiImageCommand;
import com.memecommerce.emoji.port.usecase.command.SoftDeleteEmojiPackTxnCommand;
import com.memecommerce.emoji.port.usecase.result.ApproveEmojiTxnResult;
import com.memecommerce.emoji.port.usecase.result.PatchEmojiPackTxnResult;

public interface EmojiTxnServiceV1 {
  EmojiPack create(CreateEmojiPackCommand createEmojiPackCommand);
  PatchEmojiPackTxnResult patch(PatchEmojiPackTxnCommand patchEmojiPackCommand);
  ApproveEmojiTxnResult approve(ApproveEmojiPackCommand approveEmojiPackCommand);
  void softDelete(SoftDeleteEmojiPackTxnCommand command);
  void restore(SoftDeleteEmojiPackTxnCommand command);
  EmojiImageRef patchImage(PatchEmojiPackImageCommand command);
  EmojiImageRef replacePrimaryImage(ReplacePrimaryEmojiImageCommand command);
  EmojiPack refund(RefundEmojiCommand command);
}
