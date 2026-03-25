package com.memecommerce.user.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.user.api.utils.FileUtils.UploadedFile;
import com.memecommerce.user.api.utils.MaskingUtils;
import com.memecommerce.user.port.usecase.general.response.RefreshResponse;
import com.memecommerce.user.port.usecase.general.result.UserFileSnapshotResult;
import com.memecommerce.user.port.usecase.general.result.UserResult;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserView {
  private String name;
  private String nickname;
  private String phoneNumber;
  private String email;
  private String address;
  private String role;
  private String sub;
  private String status;
  private Instant createdAt;
  private Instant updatedAt;

  // patchRole 전용
  private String oldRole;       // "현재 role"
  private String newRole;       // "변경될 role"
  private String message;       // "역할 변경 알림을 위한 메세지 "
  private List<UserFileView> userFileViews;
  private List<UserFileSnapshotResult> fileSnapshotResultList;

  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static class UserFileView{
    private String fileKey;
    private String contentType;
    private long size;
  }
  public static UserView toView(
      String id, String name, String nickname, String phoneNumber, String email,
      String address,String role, String sub, String status, Instant createdAt){
    return UserView.builder()
        .name(name)
        .nickname(nickname)
        .phoneNumber(MaskingUtils.maskPhone(phoneNumber))
        .email(MaskingUtils.maskGeneric(email))
        .address(MaskingUtils.maskGeneric(address))
        .role(role)
        .sub(sub)
        .status(status)
        .createdAt(createdAt)
        .build();
  }

  public static UserView toView(
      String name, String nickname, String phoneNumber, String address,
      Instant updatedAt){
    return UserView.builder()
        .name(name)
        .phoneNumber(phoneNumber)
        .nickname(nickname)
        .address(address)
        .updatedAt(updatedAt)
        .build();
  }

  /*dto.getNickname(), dto.getOldRole(), dto.getNewRole(), dto.getStatus(),
          requestRoleInfo.getMessage()*/
  public static UserView toRoleView(
      String nickname, String oldRole, String newRole, String status, String message,
      List<UploadedFile> uploadFiles){
    return UserView.builder()
        .nickname(nickname)
        .oldRole(oldRole)
        .newRole(newRole)
        .status(status)
        .message(message)
        .userFileViews(toUserFileViews(uploadFiles))
        .build();
  }

  public static UserView toRoleView(
      String nickname, String newRole, String status,
      List<UserFileSnapshotResult> fileSnapshotResultList){
    return UserView.builder()
        .nickname(nickname)
        .newRole(newRole)
        .status(status)
        .fileSnapshotResultList(fileSnapshotResultList)
        .build();
  }

  public static List<UserFileView> toUserFileViews(List<UploadedFile> uploadFiles){
    return uploadFiles.stream().map(UserView::toUserFileView).toList();
  }

  public static UserFileView toUserFileView(UploadedFile uploadFile){
    return UserFileView.builder()
        .fileKey(uploadFile.key())
        .contentType(uploadFile.contentType())
        .size(uploadFile.size())
        .build();
  }

  public static UserView from(UserResult updatedResult){
    return UserView.builder()
        .email(updatedResult.getEmail())
        .address(updatedResult.getAddress())
        .build();
  }
}
