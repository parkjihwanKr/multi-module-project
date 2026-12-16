package com.memecommerce.file.adapters.lambda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.app.FileApplicationServiceImplV1;
import com.memecommerce.file.app.converter.FileUploadWorkflowPayloadConverter;
import com.memecommerce.file.port.service.FileUploadWorkflowPortV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PromotionUploadWorkflowIntegrationTest {
  private final ObjectMapper json = new ObjectMapper();
  private final PresignServiceV1 presign = mock(PresignServiceV1.class);
  private final FileUploadWorkflowPortV1 workflows = mock(FileUploadWorkflowPortV1.class);

  @Test
  void illustratorPresignsTwoPublicFilesAndBindsBothToOneWorkflow() throws Exception {
    when(presign.putPublicObject(anyString(), anyString(), anyLong(), any()))
        .thenAnswer(call -> PresignResult.of("https://upload.invalid/put", call.getArgument(0), Map.of()));
    var ctx = mock(Context.class);
    when(ctx.getAwsRequestId()).thenReturn("request");
    var result = handler().handleRequest(event("ILLUSTRATOR", "promotion-image", 2), ctx);
    assertEquals(200, result.getStatusCode(), result.getBody());
    var payload = ArgumentCaptor.forClass(String.class);
    verify(workflows).createWaitingForUpload(anyString(), eq("artist"),
        eq("PROMOTION_SUBMIT_FINAL_IMAGE"), payload.capture(), anyList());
    verify(presign, times(2)).putPublicObject(anyString(), eq("image/png"), eq(10L), any());
    verify(presign, never()).putPrivateObject(anyString(), anyString(), anyLong(), any());
    var values = json.readTree(payload.getValue());
    var desktop = values.path("promotionImage").path("key").asText();
    var mobile = values.path("mobilePromotionImage").path("key").asText();
    assertFalse(desktop.isBlank());
    assertFalse(mobile.isBlank());
    assertNotEquals(desktop, mobile);
    assertEquals("promotion-1", values.path("promotionId").asText());
  }

  @Test
  void nonIllustratorsCannotSubmitPromotionImages() throws Exception {
    var result = handler().handleRequest(event("SELLER", "promotion-image", 2), null);
    assertEquals(403, result.getStatusCode());
    verifyNoInteractions(presign, workflows);
  }

  @Test
  void missingSecondImageAndWrongFileTypeAreRejectedBeforePresigning() throws Exception {
    assertEquals(400, handler().handleRequest(event("ILLUSTRATOR", "promotion-image", 1), null).getStatusCode());
    assertEquals(400, handler().handleRequest(event("ILLUSTRATOR", "product-image", 2), null).getStatusCode());
    verifyNoInteractions(presign, workflows);
  }

  private UploadsPresignHandler handler() {
    return new UploadsPresignHandler(new FileApplicationServiceImplV1(presign, workflows,
        new FileUploadWorkflowPayloadConverter(json)), json);
  }

  private APIGatewayV2HTTPEvent event(String role, String fileType, int count) throws Exception {
    var files = java.util.stream.IntStream.range(0, count).mapToObj(index -> Map.of(
        "clientFileId", index == 0 ? "desktop" : "mobile", "filename", "image.png",
        "mimeType", "image/png", "size", 10L, "type", fileType)).toList();
    var event = new APIGatewayV2HTTPEvent();
    event.setBody(json.writeValueAsString(Map.of("workflowType", "PROMOTION_SUBMIT_FINAL_IMAGE",
        "workflowPayload", json.writeValueAsString(Map.of("promotionId", "promotion-1",
            "promotionImageClientFileId", "desktop", "mobilePromotionImageClientFileId", "mobile")),
        "files", files)));
    var jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "artist", "pubId", "pub", "nickname", "artist", "role", role));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setJwt(jwt);
    var context = new APIGatewayV2HTTPEvent.RequestContext();
    context.setAuthorizer(authorizer);
    event.setRequestContext(context);
    return event;
  }
}
