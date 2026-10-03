package com.memecommerce.user.app;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceUserFileCommand;
import com.memecommerce.user.app.plan.PatchUserPlan;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.contract.usecase.request.CheckNicknameRequest;
import com.memecommerce.user.contract.usecase.request.PatchRoleRequest;
import com.memecommerce.user.contract.usecase.request.PatchUserRequest;
import com.memecommerce.user.contract.usecase.request.SoftDeleteOrRestoreRequest;
import com.memecommerce.user.contract.usecase.response.CheckNicknameResponse;
import com.memecommerce.user.contract.usecase.response.GetUserResponse;
import com.memecommerce.user.contract.usecase.response.PatchRoleResponse;
import com.memecommerce.user.contract.usecase.response.PatchUserResponse;
import com.memecommerce.user.contract.usecase.result.UserFileSnapshotResult;
import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.service.UserServiceV1;
import com.memecommerce.user.port.cognito.service.CognitoUserAttributeCommandPort;
import com.memecommerce.user.port.cognito.usecase.command.UpdateCognitoUserAttributesCommand;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserEventApplicationServiceImplV1 implements UserEventApplicationServiceV1 {

}
