package com.memecommerce.file.port.event.service;

import com.memecommerce.file.port.event.usecase.command.CreateProductDraftFilesEventCommand;
import com.memecommerce.file.port.event.usecase.command.CreatePromotionImageFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.event.usecase.result.PromotionImageFileEventSnapshot;
import java.util.Optional;
import java.util.List;

public interface FileOutboxProcessorServiceV1 {
  void publishToQueue(PublishFileOutboxToQueueCommand command);

  void consume(FileOutboxQueueMessageCommand command);

  void replaceRoleProofFiles(ReplaceRoleProofFilesEventCommand command);

  PromotionImageFileEventSnapshot createPromotionImageFile(
      CreatePromotionImageFileEventCommand command);

  void createProductDraftFiles(CreateProductDraftFilesEventCommand command);

  Optional<FileOutboxWorkflowResult> claimWorkflow(String outboxId);

  void requireExpectedObjectsUploaded(FileOutboxWorkflowResult outbox);

  List<EmojiArchiveImage> unpackEmojiArchive(
      FileOutboxWorkflowResult outbox, String archiveKey, String coverKey);

  record EmojiArchiveImage(String key, String name, String contentType, long size) {}

  void completeWorkflow(String outboxId);

  void failWorkflow(FileOutboxWorkflowResult outbox, Exception exception);

  void cleanupWorkflowFiles(FileOutboxWorkflowResult outbox);
}
