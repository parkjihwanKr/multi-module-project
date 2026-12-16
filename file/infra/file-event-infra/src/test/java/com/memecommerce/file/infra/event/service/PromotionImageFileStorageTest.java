package com.memecommerce.file.infra.event.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.infra.event.repository.FileEventAdapterV1;
import com.memecommerce.file.port.event.usecase.command.CreatePromotionImageFileEventCommand;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PromotionImageFileStorageTest {
  @Test
  @SuppressWarnings({"unchecked", "rawtypes"})
  void storesDesktopAndMobileAsDistinctPublicPromotionImageFiles() {
    var adapter = mock(FileEventAdapterV1.class);
    var service = new FileOutboxProcessorServiceImplV1(adapter, null, null, null,
        "private", "public", null);
    var desktop = service.createPromotionImageFile(new CreatePromotionImageFileEventCommand(
        "illustrator", "pub", "artist", "desktop.png", "image/png", 100L));
    var mobile = service.createPromotionImageFile(new CreatePromotionImageFileEventCommand(
        "illustrator", "pub", "artist", "mobile.webp", "image/webp", 50L));
    ArgumentCaptor<List<UploadFile>> files = ArgumentCaptor.forClass((Class) List.class);
    verify(adapter, times(2)).putFiles(files.capture());
    assertNotEquals(desktop.fileId(), mobile.fileId());
    assertEquals("desktop.png", files.getAllValues().get(0).get(0).getKey());
    var storedMobile = files.getAllValues().get(1).get(0);
    assertEquals("mobile.webp", storedMobile.getKey());
    assertEquals("image/webp", storedMobile.getContentType());
    assertEquals(50L, storedMobile.getSize());
    for (var batch : files.getAllValues()) {
      assertEquals(FileType.PROMOTION_IMAGE, batch.get(0).getFileType());
      assertEquals("public", batch.get(0).getBucket());
      assertEquals("illustrator", batch.get(0).getUserSub());
    }
  }
}
