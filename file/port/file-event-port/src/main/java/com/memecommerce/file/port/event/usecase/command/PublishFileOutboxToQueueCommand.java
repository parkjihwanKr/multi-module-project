package com.memecommerce.file.port.event.usecase.command;

import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PublishFileOutboxToQueueCommand {

  private final List<PublishFileOutboxStreamRecordCommand> records;

  @Builder
  private PublishFileOutboxToQueueCommand(List<PublishFileOutboxStreamRecordCommand> records) {
    this.records = List.copyOf(records);
  }

  public static PublishFileOutboxToQueueCommand of(PublishFileOutboxStreamRecordCommand record) {
    return PublishFileOutboxToQueueCommand.builder().records(List.of(record)).build();
  }

  public static PublishFileOutboxToQueueCommand ofList(
      List<PublishFileOutboxStreamRecordCommand> records) {
    return PublishFileOutboxToQueueCommand.builder().records(records).build();
  }

  @Getter
  public static class PublishFileOutboxStreamRecordCommand {

    private final String id;
    private final String fileId;
    private final String type;
    private final String status;
    private final Map<String, Object> payload;
    private final Long createdAt;

    @Builder
    private PublishFileOutboxStreamRecordCommand(
        String id,
        String fileId,
        String type,
        String status,
        Map<String, Object> payload,
        Long createdAt) {
      this.id = id;
      this.fileId = fileId;
      this.type = type;
      this.status = status;
      this.payload = payload;
      this.createdAt = createdAt;
    }

    public static PublishFileOutboxStreamRecordCommand of(
        String id,
        String fileId,
        String type,
        String status,
        Map<String, Object> payload,
        Long createdAt) {
      return PublishFileOutboxStreamRecordCommand.builder()
          .id(id)
          .fileId(fileId)
          .type(type)
          .status(status)
          .payload(payload)
          .createdAt(createdAt)
          .build();
    }
  }
}
