package com.memecommerce.post.api.dto;

import com.memecommerce.common.types.S3ObjectMeta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class PostRequestDto {

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class CreateOneDto {
    @NotBlank(message = "title은 필수입니다.")
    @Size(max = 100, message = "title은 100자 내로 사용해야 합니다.")
    private String title;

    @NotBlank(message = "content는 필수입니다.")
    @Size(max = 5000, message = "content는 5000자 내로 사용해야 합니다.")
    private String content;

    @Size(max = 30, message = "type은 30자 내로 사용해야 합니다.")
    private String type;

    @Size(max = 10, message = "imageKeyList는 최대 10개까지 사용할 수 있습니다.")
    private List<String> imageKeyList;

    @Size(max = 10, message = "images는 최대 10개까지 사용할 수 있습니다.")
    private List<S3ObjectMeta> images;

    @Size(max = 1024, message = "representativeImageKey는 1024자 내로 사용해야 합니다.")
    private String representativeImageKey;

    private String accessLevel;

    private boolean pinned;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchOneDto {
    @Size(max = 100, message = "title은 100자 내로 사용해야 합니다.")
    private String title;

    @Size(max = 5000, message = "content는 5000자 내로 사용해야 합니다.")
    private String content;

    @Size(max = 30, message = "type은 30자 내로 사용해야 합니다.")
    private String type;

    @Size(max = 10, message = "imageKeyList는 최대 10개까지 사용할 수 있습니다.")
    private List<String> imageKeyList;

    @Size(max = 10, message = "images는 최대 10개까지 사용할 수 있습니다.")
    private List<S3ObjectMeta> images;

    @Size(max = 1024, message = "representativeImageKey는 1024자 내로 사용해야 합니다.")
    private String representativeImageKey;

    private String accessLevel;

    private Boolean pinned;
  }

  @Getter
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  public static class PatchImageDto {
    @Size(max = 10, message = "imageKeyList는 최대 10개까지 사용할 수 있습니다.")
    private List<String> imageKeyList;

    @Size(max = 10, message = "images는 최대 10개까지 사용할 수 있습니다.")
    private List<S3ObjectMeta> images;

    @Size(max = 1024, message = "representativeImageKey는 1024자 내로 사용해야 합니다.")
    private String representativeImageKey;
  }
}