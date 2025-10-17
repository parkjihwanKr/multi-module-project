package com.memecommerce.user.api.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public final class UserResponseDto {

  private final String userSub;
  private final String role;
  private final UploadedFileDto[] files;

  @JsonCreator
  public UserResponseDto(
      @JsonProperty("userSub") String userSub,
      @JsonProperty("role") String role,
      @JsonProperty("files") UploadedFileDto[] files) {
    this.userSub = userSub;
    this.role = role;
    this.files = files;
  }

  public String getUserSub() { return userSub; }
  public String getRole() { return role; }
  public UploadedFileDto[] getFiles() { return files; }

  // 반드시 static: 비정적(inner) 클래스는
  // outer 인스턴스 참조 때문에 Jackson 직렬화가 깨지거나 메모리 누수 위험
  @JsonInclude(JsonInclude.Include.NON_NULL)
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static final class UploadedFileDto {
    private final String key;
    private final String contentType;
    private final long size;

    @JsonCreator
    public UploadedFileDto(
        @JsonProperty("key") String key,
        @JsonProperty("contentType") String contentType,
        @JsonProperty("size") long size) {
      this.key = key;
      this.contentType = contentType;
      this.size = size;
    }

    public String getKey() { return key; }
    public String getContentType() { return contentType; }
    public long getSize() { return size; }
  }
}
