package com.memecommerce.file.port.event.usecase.command;

import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class FileOutboxQueueMessageCommand {
  private final String outboxId;
  private final String fileId;
  private final Map<String, Object> payload;

  @Builder
  private FileOutboxQueueMessageCommand(
      String outboxId, String fileId, Map<String, Object> payload) {
    this.outboxId = outboxId;
    this.fileId = fileId;
    this.payload = payload;
  }

  public static FileOutboxQueueMessageCommand of(
      String outboxId, String fileId, Map<String, Object> payload) {
    return FileOutboxQueueMessageCommand.builder()
        .outboxId(outboxId)
        .fileId(fileId)
        .payload(payload)
        .build();
  }

  public static FileOutboxQueueMessageCommand from(PublishFileOutboxStreamRecordCommand record){
    return FileOutboxQueueMessageCommand.builder()
        .outboxId(record.getId())
        .fileId(record.getFileId())
        .payload(record.getPayload())
        .build();
  }
}
