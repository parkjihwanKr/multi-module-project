# File Workflow 필드 계약과 코드 스타일 정리

## 변경 내용

- FileEventApplicationServiceImplV1의 업로드, 권한 증빙, 상품 보상, 프로모션 최종안 및 실패 처리 흐름에 `// 1) ...` 형태의 단계별 한글 주석을 추가했다. 큐 발행과 이벤트 분기에도 처리 목적을 적었다.
- FileOutboxWorkflowPayloadConverter에서 타 도메인의 Payload 필드명은 해당 export 모듈의 불변 상수 클래스를 사용한다. JSON 필드명과 기존 별칭은 유지했다.

| 소유 export 모듈 | 상수 클래스 |
| --- | --- |
| product-export | ProductDraftPayloadFields |
| user-export | UserWorkflowPayloadFields |
| emoji-export | EmojiDraftPayloadFields |
| meme-emoji-export | MemeEmojiFinalPayloadFields |
| promotion-export | PromotionFinalImagePayloadFields |
| commerce-catalog-export | CommerceCatalogPayloadFields |

- requiredText, requiredLong, requiredDecimal, requiredInstant, requiredBoolean, requiredFileMetas의 기본 검증은 ValidationAssert에 위임한다. Map 조회, 별칭 선택과 타입 변환은 Converter에 유지하며, 검증 실패는 원인 예외를 보존한 FileCustomException으로 변환한다.
- Long 변환은 소수부를 절삭하지 않고 정확한 정수로 변환한다. 정수가 아닌 값과 범위를 벗어난 값은 거절한다.
- 밈 이모지 Workflow 호출부는 현재 final class의 getter를 사용한다. 사용자 및 밈 이모지 ID는 필드명 상수가 아닌 실제 Payload 값을 전달하며 기존 sub 별칭도 처리한다.
- file/product/order/payment의 Java 소스 전체에 Google Java Format 1.22.0을 적용했다. 들여쓰기, import와 줄바꿈을 정리하고, 단계 주석 사이에 빈 줄을 추가했다. 깨진 한글 주석, 영어 분류 주석과 불필요한 주석 처리 코드도 정리했다.

## 검증 결과

- 전체 백엔드 compileJava 통과.
- 관련 37개 모듈의 테스트 219개 통과. 실패, 오류, 건너뜀은 모두 0개다. 최종 재실행에서 변경 영향이 없는 테스트는 Gradle의 UP-TO-DATE 결과를 사용했다.
- 최종 실행 로그: 루트 `workflow-style-tests-final.log`.
- 실행 모듈 목록: 루트 `workflow-style-test-tasks.txt`.
- 포맷 검사: file 160개, product 162개, order 290개, payment 130개로 총 742개 Java 파일 통과. 네 도메인의 src 아래 Java 파일에 검사 누락이 없는 것도 확인했다.
- FinalImageWorkflowTest에 필수 값 누락, 소수 수량 거절, 빈 ID 거절 및 밈 이모지 Payload의 실제 값/별칭 유지 검증을 추가했다.
