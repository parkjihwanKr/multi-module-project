# 옵션 재고와 File Workflow 모듈 경계 변경

- `ProductVariantStock`는 product-contract의 `usecase.request`에 불변 final class로 유지한다. 타 도메인은 product-export가 소유한 `ProductVariantStockCommand`로 옵션별 초기 재고를 전달한다.
- file-event-app의 타 도메인 production 의존성은 각 export 모듈로 한정한다. 알림 명령 계약을 notification-export로 이동하고, 밈 이모지 이미지 입력은 export의 `MemeEmojiImageCommand`로 전달한 뒤 해당 도메인 infra에서 엔티티로 변환한다.
- file/product/order의 port는 해당 BC의 contract 객체와 모듈을 참조하지 않는다. 공통 검증과 페이지 유틸리티를 제공하는 common-contract 사용은 유지한다.
- file/product/order의 app 및 infra에서 명시적으로 생성하던 IllegalArgumentException/IllegalStateException은 해당 도메인 CustomException으로 변경했다. 원인 예외는 cause로 보존하며 잘못된 입력과 처리 실패를 구분한다.
- `SubmitMemeEmojiFinalWorkflow`, `SubmitPromotionFinalImageWorkflow` 및 중첩 이미지 객체를 public final class로 변경했다. private final 필드와 getter를 제공하고 기존 접근자 호출을 유지한다. 밈 이모지 이미지 목록은 방어적 복사한다.
- 기존 Outbox의 사용자 identity 조회 호환성을 위해 `CreateEmojiDraftWorkflow.hasOwnerIdentity()`를 보완했다.

## 검증

- 전체 백엔드 `compileJava` 통과.
- 관련 32개 모듈의 테스트 결과: 192개 통과, 실패/오류/건너뜀 0개. 변경 영향이 없는 테스트는 Gradle의 UP-TO-DATE 결과를 사용했다.
- 최종 실행 로그: 루트 `module-boundary-tests-final.log`.
- 실행 대상 목록: 루트 `module-boundary-test-tasks.txt`.
- `FinalImageWorkflowTest`는 이미지 리스트의 외부 변경 차단, 프로모션 이미지/사용자 payload 전달, 누락 이미지와 음수 크기 거절을 확인한다.
- AWS 클라이언트의 실제 서비스 호출 및 배포는 수행하지 않았다.
