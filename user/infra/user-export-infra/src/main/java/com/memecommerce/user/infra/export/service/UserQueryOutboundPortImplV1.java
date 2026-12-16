package com.memecommerce.user.infra.export.service;

import com.memecommerce.user.port.export.snapshot.MyPageUserIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.export.repository.UserQueryDdbAdapterImplV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserQueryOutboundPortImplV1 implements UserQueryOutboundPortV1 {
  private final UserQueryDdbAdapterImplV1 ddb;

  @Override
  public String getEmail(String sub) {
    return ddb.findBySub(sub).orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND)).getEmail();
  }

  @Override
  public void validateUserOrThrow(String sub) {
    ddb.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public UserSnapshot getUserSnapshot(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserSnapshot.of(user.getId(), user.getAddress(),
        user.getName(), user.getNickname(), user.getPhoneNumber());
  }

  @Override
  public String isAllowedRoleAndGetNickname(String sub) {
    User allowedUser = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(allowedUser.getRole().getAuthority().equals("ROLE_USER"))
      throw new IllegalStateException("해당 유저는 권한이 없습니다.");
    return allowedUser.getNickname();
  }

  @Override
  public void validateSellerOrAdminOrThrow(String sub){
    User admin = ddb.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(admin.getRole().equals(Role.USER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public void validateSellerOrIllustratorOrAdminOrThrow(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if (user.getRole().equals(Role.SELLER)
        || user.getRole().equals(Role.ILLUSTRATOR)
        || user.getRole().equals(Role.ADMIN)) {
      return;
    }
    throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public void validateSellerOrThrow(String sub){
    User admin = ddb.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(!admin.getRole().equals(Role.SELLER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }


  @Override
  public String getPubId(String sub) {
    return ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND)).getPubId();
  }

  @Override
  public UserFileIdentitySnapshot getUserFileIdentitySnapshot(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserFileIdentitySnapshot.of(
        user.getSub(), user.getNickname(), user.getPubId(), user.getRole().getAuthority());
  }

  @Override
  public UserFileIdentitySnapshot validateRoleApplicationOrThrow(String sub, String requestedRole) {
    User user = ddb.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    Role role = Role.fromAuthority(requestedRole);
    if (role != Role.SELLER && role != Role.ILLUSTRATOR) {
      throw new UserCustomException(UserExceptionCode.ROLE_REQUEST_NOT_ALLOWED);
    }
    return UserFileIdentitySnapshot.of(
        user.getSub(), user.getNickname(), user.getPubId(), user.getRole().getAuthority());
  }

  @Override
  public UserIdentitySnapshot getIdentitySnapshot(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserIdentitySnapshot.of(
        user.getId(), user.getSub(),
        user.getName(), user.getRole().getAuthority(), user.getNickname(), user.getPubId());
  }

  @Override
  public void validAdminRole(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if (!user.getRole().equals(Role.ADMIN))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public String getNickname(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return user.getNickname();
  }
  
  @Override
  public UserIdentitySnapshot getAdmin(){
    List<User> adminList = ddb.findAllAdmin(Role.ADMIN.getAuthority());
    // 2) 랜덤으로 admin 한 명 선택 - 임시
    User admin = adminList.get(getRandomIndex(adminList.size()));

    // 3) admin Snapshot
    return UserIdentitySnapshot.of(
        admin.getId(), admin.getSub(),
        admin.getName(), admin.getRole().getAuthority(), admin.getNickname(), admin.getPubId());
  }

  @Override
  public UserIdentitySnapshot getSeller(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if (!user.getRole().equals(Role.SELLER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    return UserIdentitySnapshot.of(
        user.getId(), user.getSub(),
        user.getName(), user.getRole().getAuthority(), user.getNickname(), user.getPubId());
  }

  @Override
  public MyPageUserIdentitySnapshot getMyPageIdentitySnapshot(String sub) {
    User user = ddb.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return MyPageUserIdentitySnapshot.of(
        user.getSub(), user.getNickname(), user.getRole().name(),
        user.getName(), user.getPhoneNumber(), user.getEmail(), user.getAddress());
  }

  private int getRandomIndex(int size) {
    return ThreadLocalRandom.current().nextInt(size);
  }
}
