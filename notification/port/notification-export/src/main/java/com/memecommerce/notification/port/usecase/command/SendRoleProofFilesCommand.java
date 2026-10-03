package com.memecommerce.notification.port.usecase.command;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationSeverity;
import com.memecommerce.notification.domain.factory.NotificationFactory;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import java.time.Instant;

public final class SendRoleProofFilesCommand {
   private final String recipientSub;
   private final String role;

   private SendRoleProofFilesCommand(String recipientSub, String role) {
      this.recipientSub = recipientSub;
      this.role = role;
   }

   public static SendRoleProofFilesCommand of(String recipientSub, String role) {
      return new SendRoleProofFilesCommand(recipientSub, role);
   }

   public static Notification toNotification(Instant now, SendRoleProofFilesCommand command) {
      return NotificationFactory.of(now, "file", "RoleProofFiles", command.recipientSub, NotificationConstants.EVENT_TYPE_ROLE_PROOF_FILES_REPLACED, "ROLE_PROOF_FILES", NotificationAudienceType.USER, NotificationAudienceType.SYSTEM, NotificationChannel.IN_APP, NotificationSeverity.NORMAL, command.recipientSub, "system", command.recipientSub, NotificationConstants.EVENT_TYPE_ROLE_PROOF_FILES_REPLACED, "권한 증빙 문서가 등록되었습니다.", command.role + " 권한 증빙 문서가 등록 또는 수정되었습니다.", "role-proof-files-replaced:" + command.recipientSub + ":" + command.role, "{\"role\":\"" + command.role + "\"}", "{\"eventType\":\"" + NotificationConstants.EVENT_TYPE_ROLE_PROOF_FILES_REPLACED + "\"}");
   }
}
