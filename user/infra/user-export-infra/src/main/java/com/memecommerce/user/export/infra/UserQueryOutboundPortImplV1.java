package com.memecommerce.user.export.infra;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.contract.client.UserQueryOutboundPortV1;
import com.memecommerce.user.export.repository.UserQueryRepositoryV1;
import com.memecommerce.user.contract.snapshot.MyPageUserIdentitySnapshot;
import com.memecommerce.user.contract.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.contract.snapshot.UserSnapshot;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserQueryOutboundPortImplV1 implements UserQueryOutboundPortV1 {
  private final UserQueryRepositoryV1 userQueryRepository;

  @Override
  public void validateUserOrThrow(String sub) {
    userQueryRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public UserSnapshot getUserSnapshot(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserSnapshot.from(user);
  }

  @Override
  public String isAllowedRoleAndGetNickname(String sub) {
    User allowedUser = userQueryRepository.getUser(sub);
    if(allowedUser.getRole().getAuthority().equals("ROLE_USER"))
      throw new IllegalStateException("해당 유저는 권한이 없습니다.");
    return allowedUser.getNickname();
  }

  @Override
  public void validateSellerOrAdminOrThrow(String sub){
    User admin = userQueryRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(admin.getRole().equals(Role.USER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public void validateSellerOrIllustratorOrAdminOrThrow(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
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
    User admin = userQueryRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(!admin.getRole().equals(Role.SELLER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }


  @Override
  public String getPubId(String sub) {
    return userQueryRepository.getPubIdBySubOrThrow(sub);
  }

  @Override
  public UserFileIdentitySnapshot getUserFileIdentitySnapshot(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserFileIdentitySnapshot.of(
        user.getSub(), user.getNickname(), user.getPubId(), user.getRole());
  }

  @Override
  public UserIdentitySnapshot getIdentitySnapshot(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserIdentitySnapshot.from(user);
  }

  @Override
  public void validAdminRole(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if (!user.getRole().equals(Role.ADMIN))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public String getNickname(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return user.getNickname();
  }
  
  @Override
  public UserIdentitySnapshot getAdmin(){
    List<User> adminList = userQueryRepository.findAllAdmin(Role.ADMIN.getAuthority());
    // 2) 랜덤으로 admin 한 명 선택 - 임시
    User admin = adminList.get(getRandomIndex(adminList.size()));

    // 3) admin Snapshot
    return UserIdentitySnapshot.from(admin);
  }

  @Override
  public UserIdentitySnapshot getSeller(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if (!user.getRole().equals(Role.SELLER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
    return UserIdentitySnapshot.from(user);
  }

  @Override
  public MyPageUserIdentitySnapshot getMyPageIdentitySnapshot(String sub) {
    User user = userQueryRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return MyPageUserIdentitySnapshot.from(user);
  }

  private int getRandomIndex(int size) {
    return ThreadLocalRandom.current().nextInt(size);
  }
}
