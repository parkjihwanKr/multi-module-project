package com.memecommerce.file.port.export;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.emoji.EmojiFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.emoji.PatchEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.command.memeemoji.DeleteMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import com.memecommerce.file.port.usecase.command.emoji.DeleteEmojiFileCommand;
import com.memecommerce.file.port.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.file.port.usecase.command.post.ReplacePostImageFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductCertificateFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductImageFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.file.port.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.usecase.command.user.ReplaceUserFileCommand;
import com.memecommerce.file.port.usecase.snapshot.FileSnapshot;
import java.util.List;

public interface FileOutboundPortV1 {

  List<FileSnapshot> replaceRoleProofFiles(ReplaceRoleProofFilesCommand command);
  EnqueueProductFileCleanupCommand createProductFilesWithCleanupHandle(
      CreateProductFilesCommand command);
  List<StoredFileRef> createProductCertificateFiles(
      CreateProductCertificateFilesCommand command);
  List<StoredFileRef> createProductImageFiles(
      CreateProductImageFilesCommand command);
  void deleteProductFiles(DeleteProductFilesCommand command);
  void enqueueProductFileCleanupOutbox(EnqueueProductFileCleanupCommand command);
  void deleteOwnedProductFilesByKeys(DeleteOwnedProductFilesCommand command);
  EnqueueProductFileCleanupCommand replaceProductFilesWithCleanupHandle(
      ReplaceProductFilesCommand command);
  List<FileSnapshot> createEmojiImageFiles(CreateEmojiFileCommand command);
  List<FileSnapshot> replaceEmojiImageFiles(PatchEmojiFileCommand command);
  void deleteEmojiImageFiles(DeleteEmojiFileCommand command);
  List<FileSnapshot> createMemeEmojiFile(CreateMemeEmojiImageCommand command);
  List<FileSnapshot> replaceMemeEmojiFile(PatchMemeEmojiImageCommand command);
  void deleteMemeEmojiFile(DeleteMemeEmojiImageCommand command);
  List<FileSnapshot> replaceUserFile(ReplaceUserFileCommand command);
  List<StoredFileRef> createPostImageFiles(CreatePostImageFilesCommand command);
  List<StoredFileRef> replacePostImageFiles(ReplacePostImageFilesCommand command);
  void enqueuePostFileCleanupOutbox(EnqueueFileCleanupCommand command);
  FileSnapshot getSnapshotByPubId(String pubId);
  EmojiFileCleanupCommand createEmojiImageFilesWithCleanupHandle(
      CreateEmojiFileCommand createEmojiFileCommand);
  void enqueueEmojiFileCleanupOutbox(EmojiFileCleanupCommand command);
}
