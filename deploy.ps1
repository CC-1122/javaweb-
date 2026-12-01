<# 
  森知平台 一键部署脚本
  用法:
    ./deploy.ps1                  # 拉最新 main → 构建 → 上传 → 重启 → 验证
    ./deploy.ps1 -Branch feature  # 部署指定分支
    ./deploy.ps1 -SkipBuild       # 跳过 Maven 构建
    ./deploy.ps1 -RestartOnly     # 只重启服务器（紧急用）

  前置条件: Git + JDK8 + Maven3.8+ + SSH免密 root@47.114.123.218
            第一次使用请跑 ./setup-ssh.ps1
#>

param(
    [string]$Branch = "main",
    [switch]$SkipBuild,
    [switch]$RestartOnly
)

$PROJECT_ROOT = Split-Path -Parent $MyInvocation.MyCommand.Path
$WAR_NAME = "senzhi-platform.war"
$LOCAL_WAR = "$PROJECT_ROOT\ssm-skeleton\target\$WAR_NAME"
$REMOTE_WAR = "/opt/apache-tomcat-9.0.124/webapps/$WAR_NAME"
$REMOTE_APP = "/opt/apache-tomcat-9.0.124/webapps/senzhi-platform"
$REMOTE_WORK = "/opt/apache-tomcat-9.0.124/work/Catalina/localhost/senzhi-platform"
$SERVER = "root@47.114.123.218"
$URL = "http://47.114.123.218:8080/senzhi-platform"

function Write-Step { param([string]$T) Write-Host ""; Write-Host "==== $T ====" -ForegroundColor Cyan }
function Write-OK   { param([string]$M) Write-Host "[OK] $M" -ForegroundColor Green }
function Write-Fail { param([string]$M) Write-Host "[FAIL] $M" -ForegroundColor Red }

# helper: run external cmd, show output, check exit code
function Run-Cmd { param([string]$Desc, [string]$Cmd)
    Write-Host "  > $Desc" -ForegroundColor DarkGray
    Invoke-Expression $Cmd 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "$Desc 失败 (exit=$LASTEXITCODE)"; exit 1 }
}

# ─── RestartOnly ───
if ($RestartOnly) {
    Write-Step "紧急重启 Tomcat"
    Run-Cmd "清理旧目录" "ssh $SERVER `"rm -rf $REMOTE_APP $REMOTE_WORK`""
    Run-Cmd "重启 Tomcat" "ssh $SERVER `"systemctl restart senzhi-tomcat`""
    Write-OK "已发送重启命令，等待 25 秒..."
    Start-Sleep 25
    try {
        $code = (Invoke-WebRequest -Uri "$URL/page/login" -UseBasicParsing -TimeoutSec 15).StatusCode
        if ($code -eq 200) { Write-OK "服务已恢复  HTTP $code" }
        else { Write-Fail "HTTP $code" }
    } catch { Write-Fail "启动超时" }
    return
}

# ─── 1. 环境检查 ───
Write-Step "前置检查"
$missing = @()
foreach ($c in "git","java","mvn","ssh","scp") {
    if (-not (Get-Command $c -ErrorAction SilentlyContinue)) { $missing += $c }
}
if ($missing.Count -gt 0) { Write-Fail "缺少: $($missing -join ', ')"; exit 1 }
Write-OK "Git / JDK / Maven / SSH 都在"

# ─── 2. 拉最新 ───
Write-Step "拉取 $Branch 分支最新代码"
Push-Location $PROJECT_ROOT
git fetch origin 2>&1 | Out-Host
git checkout $Branch 2>&1 | Out-Host
git pull origin $Branch 2>&1 | Out-Host
if ($LASTEXITCODE -ne 0) { Write-Fail "git 拉取失败"; Pop-Location; exit 1 }
Pop-Location
Write-OK "代码已是最新"

# ─── 3. Maven 构建 ───
if (-not $SkipBuild) {
    Write-Step "Maven 构建 (skipTests)"
    Push-Location "$PROJECT_ROOT\ssm-skeleton"
    mvn clean package -DskipTests 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "Maven 构建失败"; Pop-Location; exit 1 }
    Pop-Location
    if (-not (Test-Path $LOCAL_WAR)) { Write-Fail "war 没生成: $LOCAL_WAR"; exit 1 }
    $sizeMB = [math]::Round((Get-Item $LOCAL_WAR).Length / 1MB, 1)
    Write-OK "构建完成  $WAR_NAME  ($sizeMB MB)"
} else {
    if (-not (Test-Path $LOCAL_WAR)) { Write-Fail "war 不存在，去掉 -SkipBuild 先构建"; exit 1 }
    Write-OK "跳过构建，使用已有 war"
}

# ─── 4. 备份旧 war + 上传新 war ───
Write-Step "备份旧 war + 上传新 war"
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backup_cmd = "if [ -f $REMOTE_WAR ]; then cp $REMOTE_WAR /opt/backup/war/${WAR_NAME}-$timestamp; echo '旧 war 已备份'; else echo '无旧 war 需要备份'; fi"
ssh $SERVER $backup_cmd 2>&1 | Out-Host
Write-Host "  > 上传新 war..." -ForegroundColor DarkGray
scp $LOCAL_WAR "${SERVER}:${REMOTE_WAR}" 2>&1 | Out-Host
if ($LASTEXITCODE -ne 0) { Write-Fail "上传失败，可能 SSH 免密没配好，跑 ./setup-ssh.ps1"; exit 1 }
Write-OK "上传完成"

# ─── 5. 清理 + 重启 ───
Write-Step "清理旧文件 + 重启 Tomcat"
ssh $SERVER "rm -rf $REMOTE_APP $REMOTE_WORK; systemctl restart senzhi-tomcat" 2>&1 | Out-Host
if ($LASTEXITCODE -ne 0) { Write-Fail "重启命令发送失败"; exit 1 }
Write-OK "已发送重启命令，等待 25 秒启动..."

# ─── 6. 健康检查 ───
Start-Sleep 25
Write-Step "健康检查"

$code = 0
try { $code = (Invoke-WebRequest -Uri "$URL/page/login" -UseBasicParsing -TimeoutSec 15).StatusCode }
catch {
    Write-Host "  首次没响应，再等 15 秒..."
    Start-Sleep 15
    try { $code = (Invoke-WebRequest -Uri "$URL/page/login" -UseBasicParsing -TimeoutSec 15).StatusCode }
    catch { Write-Fail "启动超时"; $code = -1 }
}

if ($code -eq 200) {
    Write-OK "部署成功! HTTP $code →  $URL/page/login"
    Write-Host ""
    Write-Host "默认账号:     superadmin / 123456"
    Write-Host "实时看日志:   ssh $SERVER tail -f /opt/apache-tomcat-9.0.124/logs/localhost.2026-12-01.log"
    Write-Host "重启服务器:   ssh $SERVER systemctl restart senzhi-tomcat"
    Start-Process "$URL/page/login"
} else {
    Write-Fail "启动失败 (HTTP $code)，最近 30 行错误日志："
    ssh $SERVER "tail -30 /opt/apache-tomcat-9.0.124/logs/localhost.2026-12-01.log"
    exit 1
}
