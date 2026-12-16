package com.memecommerce.meme.infra.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.domain.exception.MemeCustomException;
import com.memecommerce.meme.domain.exception.MemeExceptionCode;
import com.memecommerce.meme.infra.repository.MemeSnapshotDdbAdapterV1;
import com.memecommerce.meme.port.service.MemeSnapshotServiceV1;
import com.memecommerce.meme.port.usecase.payload.MemeCatalogItemPayload;
import com.memecommerce.meme.port.usecase.payload.MemeCatalogPayload;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@RequiredArgsConstructor
public class MemeSnapshotServiceImplV1 implements MemeSnapshotServiceV1 {
  private static final int CATALOG_VERSION = 1;
  private static final String CATALOG_KEY = "meme/meme.json";

  private final MemeSnapshotDdbAdapterV1 adapter;
  private final S3Client s3Client;
  private final ObjectMapper objectMapper;
  private final Clock clock;
  private final String publicSnapshotBucket;

  @Override
  public List<Meme> getActiveMemes() {
    return adapter.getActiveMemes();
  }

  @Override
  public void publish(List<Meme> memes) {
    List<MemeCatalogItemPayload> items = memes.stream()
        .map(meme -> new MemeCatalogItemPayload(meme.getId(), meme.getName(), meme.getDescription(),
            meme.getAllowDerivative(), meme.getAllowCommercialUse()))
        .toList();
    MemeCatalogPayload payload =
        new MemeCatalogPayload(CATALOG_VERSION, Instant.now(clock).toString(), items);
    byte[] json = serialize(payload);
    s3Client.putObject(PutObjectRequest.builder()
        .bucket(publicSnapshotBucket)
        .key(CATALOG_KEY)
        .contentType("application/json; charset=utf-8")
        .cacheControl("public, max-age=300, s-maxage=300")
        .build(), RequestBody.fromBytes(json));
  }

  private byte[] serialize(MemeCatalogPayload payload) {
    try {
      return objectMapper.writeValueAsBytes(payload);
    } catch (JsonProcessingException exception) {
      MemeCustomException failure =
          new MemeCustomException(MemeExceptionCode.CATALOG_SERIALIZATION_FAILED);
      failure.initCause(exception);
      throw failure;
    }
  }
}

