package com.memecommerce.file.port.event.service;

import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import java.util.Optional;

public interface FileOutboxProcessorServiceV1 {
  void publishToQueue(PublishFileOutboxToQueueCommand command);
  void consume(FileOutboxQueueMessageCommand command);
  void replaceRoleProofFiles(ReplaceRoleProofFilesEventCommand command);
  Optional<FileOutboxWorkflowResult> claimWorkflow(String outboxId);
  void requireExpectedObjectsUploaded(FileOutboxWorkflowResult outbox);
  void completeWorkflow(String outboxId);
  void failWorkflow(FileOutboxWorkflowResult outbox, Exception exception);
}
