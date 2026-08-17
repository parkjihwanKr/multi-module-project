Set-Location "C:\Users\user\intellij-workspace\multi-module-project"

$deployEnv = "dev"
$region = "ap-northeast-2"
$artifactBucket = "maven-meme-commerce-apne2"
$scope = "manual/$(git rev-parse --short HEAD)"
$artifactKey = "snapshots/lambda/lambda-emoji-adapters/$scope/lambda-emoji-adapters.jar"
$templatePath = Join-Path $env:TEMP "emoji-$deployEnv-cfn.yml"

# 일부 Windows 환경에서 AWS CLI가 비-ASCII 템플릿 문자를 해석하지 못한다.
# 리소스 식별자는 ASCII이므로 주석/설명만 ASCII 임시본으로 정규화해 배포한다.
$templateBody = Get-Content -LiteralPath "infra/cfn/emoji/emoji.yml" -Raw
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

$cognitoClientId = Get-StackOutput "memeowhub-auth-$deployEnv" "UserPoolClientId"
$cognitoUserPoolId = Get-StackOutput "memeowhub-auth-$deployEnv" "UserPoolId"
$commerceCatalogOutboxTableName = Get-StackOutput "memeowhub-commerce-catalog-$deployEnv" "CommerceCatalogOutboxTableName"
$commerceMetricTableName = Get-StackOutput "memeowhub-commerce-metric-$deployEnv" "CommerceMetricTableName"
$filesTableName = Get-StackOutput "memeowhub-file-$deployEnv" "FilesTableName"

& .\gradlew.bat :emoji:adapters:lambda:shadowJar -x test -x javadoc --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Emoji Lambda shadow JAR build failed" }

$jar = Get-ChildItem "emoji\adapters\lambda\build\libs\*-all.jar" | Select-Object -First 1 -ExpandProperty FullName
if ([string]::IsNullOrWhiteSpace($jar)) { throw "Emoji shadow JAR was not found" }

aws s3 cp $jar "s3://$artifactBucket/$artifactKey" --region $region
if ($LASTEXITCODE -ne 0) { throw "Emoji JAR upload failed" }

aws s3api head-object --bucket $artifactBucket --key $artifactKey --region $region
if ($LASTEXITCODE -ne 0) { throw "Emoji artifact verification failed" }

aws cloudformation validate-template --template-body "file://$templatePath" --region $region
if ($LASTEXITCODE -ne 0) { throw "Emoji CloudFormation template validation failed" }

aws cloudformation deploy `
  --stack-name "memeowhub-emoji-$deployEnv" `
  --template-file $templatePath `
  --capabilities CAPABILITY_NAMED_IAM `
  --no-fail-on-empty-changeset `
  --region $region `
  --parameter-overrides `
    DeployEnv=$deployEnv `
    ArtifactBucket=$artifactBucket `
    ArtifactKey=$artifactKey `
    CognitoClientId=$cognitoClientId `
    CognitoUserPoolId=$cognitoUserPoolId `
    CommerceCatalogOutboxTableName=$commerceCatalogOutboxTableName `
    CommerceMetricTableName=$commerceMetricTableName `
    FilesTableName=$filesTableName

if ($LASTEXITCODE -ne 0) { throw "Emoji CloudFormation deploy failed" }
