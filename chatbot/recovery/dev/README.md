# chatbot-dev 복구안

AWS 읽기 조회로 확인한 상태:
- memeowhub-chatbot-dev 스택은 삭제되었습니다.
- KnowledgeRole과 문서 버킷은 남아 있으며 활성 소유 스택이 확인되지 않습니다.
- chatbot-*-ap-northeast-2-dev 벡터 버킷은 없습니다.
- 배포자 memeowhub-admin에게 logs:DescribeLogGroups 권한이 없습니다.

## 최소 변경

1. logs-permission-change.json: 실제 배포된 IAM 스택에 로그 목록 조회 권한 한 문장만 추가합니다. iam-stack-logs-fix.json은 다른 설정을 보존한 전체 템플릿입니다. 파라미터는 iam-stack-use-previous-parameters.json으로 기존 값을 유지합니다.
2. chatbot-import.json과 chatbot-resources-to-import.json: 기존 KnowledgeRole과 DocumentBucket을 memeowhub-chatbot-dev로 가져옵니다. 역할의 현재 신뢰 정책과 인라인 정책을 복사했으며 두 리소스 모두 Retain입니다. 문서를 삭제하지 않습니다.
3. import 완료 후 scripts/deploy-chatbot.ps1로 정상 배포합니다. 새 벡터 저장소와 KB 생성 후 기존 S3 문서를 ingestion해야 검색할 수 있습니다.

## 검증 및 적용 상태

IAM 변경이 기존 정책의 로그 조회 권한 한 문장 추가뿐인 것을 로컬 비교로 확인했습니다. AWS get-template-summary로 두 리소스의 import 식별자를 검증했습니다.

사용자 승인 후 AWS에 복구를 적용했습니다.

- IAM 스택: MemeowhubAdminCommerceMetricDeployPolicy 한 개만 Modify하고 Replacement=False인 것을 확인한 뒤 실행했습니다. memeowhub-gitaction-cfn은 UPDATE_COMPLETE입니다.
- 챗봇 스택: DocumentBucket과 KnowledgeRole 두 개만 Import하는 것을 확인한 뒤 실행했습니다. memeowhub-chatbot-dev는 IMPORT_COMPLETE입니다. 기존 리소스의 물리 이름은 동일합니다.
- logs describe-log-groups 실제 호출이 성공했습니다.
- Windows PowerShell 5.1에서 scripts/deploy-chatbot.ps1 -DeployEnv dev -PreflightOnly가 종료 코드 0으로 통과했습니다.

초기 변경 세트 식별자는 iam-changeset.json과 import-changeset.json에 보관했습니다.

## 후속 수동 배포 검증

추가로 누락된 iam:UpdateRole을 기존 챗봇 역할 ARN 범위에 적용하고 실패한 롤백을 복구했습니다. 보존된 벡터 버킷·인덱스도 Import했습니다.

이후 deploy-chatbot.ps1을 직접 실행하여 확인한 상품 KB 이름 중복은 스크립트 준비 단계에서 처리하도록 수정했습니다. 기존 상품 KB TJJP3BPSMP를 Import하고, 삭제 실패 상태의 기존 데이터 소스를 보존한 채 product-documents-managed를 생성했습니다.

수정한 deploy-chatbot.ps1의 일반 배포가 종료 코드 0으로 성공했습니다. Guide KB와 양쪽 데이터 소스·Lambda·API·이벤트 연결이 생성됐습니다. 같은 스크립트의 -PreflightOnly도 성공했으며 API 인사 요청은 HTTP 200과 GUIDE 응답을 반환했습니다. 실제 지식 검색 품질과 상품 색인 ingestion은 이 배포 검증에 포함하지 않았습니다.

전체 IAM 템플릿은 실제 현재 스택을 기준으로 작성했습니다. 로컬 cfn.yml의 다른 미배포 변경은 함께 적용하지 않습니다.
