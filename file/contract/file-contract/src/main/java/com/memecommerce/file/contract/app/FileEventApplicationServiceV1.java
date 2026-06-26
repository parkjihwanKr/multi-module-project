package com.memecommerce.file.contract.app;

import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;

public interface FileEventApplicationServiceV1 {
  void publishCleanupOutbox(PublishFileOutboxToQueueRequest command);
  void consumeCleanupOutbox(FileOutboxQueueMessage message);
}
