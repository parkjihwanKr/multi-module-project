# Deploy Parameter settings - $dev
param(
  [ValidateSet("dev", "prod")]
  [string]$deployEnv = "dev",
  [switch]$Seed
)

# 현재 위치 및 파라미터 선언
Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"
$artifactKey = "snapshots/lambda/lambda-meme-adapters/$scope/lambda-meme-adapters.jar"
$templatePath = Join-Path $env:TEMP "meme-$deployEnv-cfn.yml"

$templateBody = Get-Content -LiteralPath "infra/cfn/meme/meme.yml" -Raw
$templateBody = [regex]::Replace($templateBody, '[^\x00-\x7F]', '?')
Set-Content -LiteralPath $templatePath -Value $templateBody -Encoding ascii

# $StackName, $OutputKey를 aws cfn의 stack을 통해 $value 값으로 넣음
function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks --stack-name $StackName --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" --output text --region $region
  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

# 타 도메인의 cfn을 참고하여 파라미터 값 초기화
$sessionAuthorizerArn = Get-StackOutput "memeowhub-user-$deployEnv" "SessionAuthorizerArn"
$usersTableName = "memeowhub-users-$deployEnv"

# :meme:adapters:lambda 모듈의 shadowJar 빌드
& .\gradlew.bat :meme:adapters:lambda:shadowJar -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Meme Lambda shadow JAR build failed" }

# meme shadowJar 이름 선언 및 $jar 값 초기화
$jar = Get-ChildItem "meme\adapters\lambda\build\libs\*-all.jar" | Select-Object -First 1 -ExpandProperty FullName
if ([string]::IsNullOrWhiteSpace($jar)) { throw "Meme shadow JAR was not found" }

# S3에 $jar 파일 키를 복사
aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme JAR upload failed" }

# s3 api를 HEAD 요청을 먼저 해서, verification 확인
aws s3api head-object --bucket $artifactBucket --key $artifactKey --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme artifact verification failed" }

# cfn 템플릿 파일 검증
aws cloudformation validate-template --template-body "file://$templatePath" --region $region
if ($LASTEXITCODE -ne 0) { throw "Meme CloudFormation template validation failed" }

# cfn 템플릿 파일 배포
aws cloudformation deploy `
  --stack-name "memeowhub-meme-$deployEnv" `
  --template-file $templatePath `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$artifactKey `
    SessionAuthorizerArn=$sessionAuthorizerArn `
    UsersTableName=$usersTableName `
    CreateApiMapping=true

if ($LASTEXITCODE -ne 0) { throw "Meme CloudFormation deploy fail" }
