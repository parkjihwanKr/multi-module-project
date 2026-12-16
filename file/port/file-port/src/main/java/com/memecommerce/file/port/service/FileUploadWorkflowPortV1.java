package com.memecommerce.file.port.service;

import java.util.List;

public interface FileUploadWorkflowPortV1 {
  void createWaitingForUpload(
      String uploadIntentId,
      String userSub,
      String eventType,
      String workflowPayload,
      List<String> expectedObjectKeys);
}
