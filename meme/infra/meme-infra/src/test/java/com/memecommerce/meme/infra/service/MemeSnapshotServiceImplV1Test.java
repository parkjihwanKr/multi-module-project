package com.memecommerce.meme.infra.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.repository.MemeSnapshotDdbAdapterV1;
import com.memecommerce.meme.port.usecase.payload.MemeCatalogPayload;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

class MemeSnapshotServiceImplV1Test {
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void publishesPublicCatalogUsingInjectedClock() throws Exception {
    var adapter = mock(MemeSnapshotDdbAdapterV1.class);
    S3Client s3 = mock(S3Client.class);
    var service = new MemeSnapshotServiceImplV1(adapter, s3, new ObjectMapper(), CLOCK, "bucket");
    Meme meme = Meme.builder().id("a").name("Active").description("Public description")
        .allowDerivative(true).allowCommercialUse(false).build();

    service.publish(List.of(meme));

    ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
    ArgumentCaptor<RequestBody> body = ArgumentCaptor.forClass(RequestBody.class);
    verify(s3).putObject(request.capture(), body.capture());
    assertEquals("bucket", request.getValue().bucket());
    assertEquals("meme/meme.json", request.getValue().key());
    assertEquals("public, max-age=300, s-maxage=300", request.getValue().cacheControl());
    try (var stream = body.getValue().contentStreamProvider().newStream()) {
      var json = new ObjectMapper().readTree(stream);
      assertEquals(1, json.get("version").asInt());
      assertEquals("2026-01-01T00:00:00Z", json.get("generatedAt").asText());
      assertEquals("a", json.get("items").get(0).get("id").asText());
      assertFalse(json.get("items").get(0).get("allowCommercialUse").asBoolean());
      assertEquals("Public description", json.get("items").get(0).get("description").asText());
    }
    verifyNoInteractions(adapter);
  }

  @Test
  void serializationFailurePreservesCauseAndDoesNotOverwriteS3() throws Exception {
    var adapter = mock(MemeSnapshotDdbAdapterV1.class);
    S3Client s3 = mock(S3Client.class);
    ObjectMapper mapper = mock(ObjectMapper.class);
    JsonProcessingException cause = new JsonProcessingException("invalid catalog") {};
    when(mapper.writeValueAsBytes(any(MemeCatalogPayload.class))).thenThrow(cause);
    var service = new MemeSnapshotServiceImplV1(adapter, s3, mapper, CLOCK, "bucket");

    MemeCustomException failure = assertThrows(MemeCustomException.class,
        () -> service.publish(List.of()));

    assertEquals(MemeExceptionCode.CATALOG_SERIALIZATION_FAILED, failure.getCode());
    assertSame(cause, failure.getCause());
    verifyNoInteractions(s3);
  }

  @Test
  void getActiveMemesDelegatesOnlyToDdbAdapter() {
    var adapter = mock(MemeSnapshotDdbAdapterV1.class);
    S3Client s3 = mock(S3Client.class);
    List<Meme> memes = List.of(Meme.builder().id("a").build());
    when(adapter.getActiveMemes()).thenReturn(memes);
    var service = new MemeSnapshotServiceImplV1(adapter, s3, new ObjectMapper(), CLOCK, "bucket");

    assertSame(memes, service.getActiveMemes());

    verifyNoInteractions(s3);
  }
}

