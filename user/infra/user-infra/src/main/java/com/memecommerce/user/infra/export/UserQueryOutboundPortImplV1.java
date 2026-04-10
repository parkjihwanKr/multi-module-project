package com.memecommerce.user.infra.export;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserQueryOutboundPortImplV1 implements UserQueryOutboundPortV1 {
  private final UserQueryRepositoryV1 userCrudRepository;

  @Override
  public void validateUserOrThrow(String sub) {
    userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public UserSnapshot getUserSnapshot(String sub) {
    User user = userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserSnapshot.from(user);
  }

  @Override
  public String isAllowedRoleAndGetNickname(String sub) {
    User allowedUser = userCrudRepository.getUser(sub);
    if(allowedUser.getRole().getAuthority().equals("ROLE_USER"))
      throw new IllegalStateException("해당 유저는 권한이 없습니다.");
    return allowedUser.getNickname();
  }

  @Override
  public void validateSellerOrAdminOrThrow(String sub){
    User admin = userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(admin.getRole().equals(Role.USER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public void validateSellerOrThrow(String sub){
    User admin = userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(!admin.getRole().equals(Role.SELLER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }


  @Override
  public String getPubId(String sub) {
    return userCrudRepository.getPubIdBySubOrThrow(sub);
  }

  @Override
  public UserFileIdentitySnapshot getUserFileIdentitySnapshot(String sub) {
    User user = userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserFileIdentitySnapshot.of(user.getSub(), user.getNickname(), user.getPubId());
  }

  @Override
  public UserIdentitySnapshot getIdentitySnapshot(String sub) {
    User user = userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserIdentitySnapshot.of(user.getId(), user.getSub(), user.getRole().getAuthority());
  }

  @Override
  public void validAdminRole(String sub) {
    User user = userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if (!user.getRole().equals(Role.ADMIN))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public String getNickname(String sub) {
    User user = userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return user.getNickname();
  }
}
