param(
  [ValidateSet("dev", "prod")]
  [string]$deployEnv = "dev"
)

Set-Location "C:\Users\user\intellij-workspace\multi-module-project"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"
$artifactKey = "snapshots/lambda/emoji-item-entitlement-adapters/$scope/emoji-item-entitlement-adapters-lambda.jar"
$templatePath = Join-Path $env:TEMP "emoji-item-entitlement-$deployEnv-cfn.yml"

# AWS CLI Windows 환경의 비 ASCII 템플릿 파싱 문제를 피한다.
$templateBody = Get-Content -LiteralPath "infra/cfn/emoji-item-entitlement/emoji-item-entitlement.yml" -Raw
$templateBody = [regex]::Replace($templateBody, '[^\x00-\x7F]', '?')
Set-Content -LiteralPath $templatePath -Value $templateBody -Encoding ascii

function Get-StackOutput {
  param([string]$StackName, [string]$OutputKey)

  $value = aws cloudformation describe-stacks --stack-name $StackName --query "Stacks[0].Outputs[?OutputKey=='$OutputKey'].OutputValue | [0]" --output text --region $region
  if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($value) -or $value -eq "None") {
    throw "Missing CloudFormation output: $StackName / $OutputKey"
  }
  return $value
}

$sessionAuthorizerArn = Get-StackOutput "memeowhub-user-$deployEnv" "SessionAuthorizerArn"
& .\gradlew.bat :emoji-item-entitlement:adapters:lambda-emoji-item-entitlement-adapters:shadowJar -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Emoji item entitlement Lambda shadow JAR build failed" }

$jar = Get-ChildItem "emoji-item-entitlement\adapters\lambda\build\libs\emoji-item-entitlement-adapters-lambda.jar" | Select-Object -First 1 -ExpandProperty FullName
if ([string]::IsNullOrWhiteSpace($jar)) { throw "Emoji item entitlement shadow JAR was not found" }

$emojisTableName = Get-StackOutput "memeowhub-emoji-$deployEnv" "EmojiTableName"

aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Emoji item entitlement JAR upload failed" }

aws s3api head-object --bucket $artifactBucket --key $artifactKey --region $region
if ($LASTEXITCODE -ne 0) { throw "Emoji item entitlement artifact verification failed" }

aws cloudformation validate-template --template-body "file://$templatePath" --region $region
if ($LASTEXITCODE -ne 0) { throw "Emoji item entitlement CloudFormation template validation failed" }

aws cloudformation deploy `
  --stack-name "memeowhub-emoji-item-entitlement-$deployEnv" `
  --template-file $templatePath `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$artifactKey `
    SessionAuthorizerArn=$sessionAuthorizerArn `
    EmojisTableName=$emojisTableName `
    CreateApiMapping=true

if ($LASTEXITCODE -ne 0) { throw "Emoji item entitlement CloudFormation deploy failed" }
