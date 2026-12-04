<#
  森知平台 一键自动部署脚本（javaweb- 分支 → 阿里云 47.114.123.218）

  用法:
    .\deploy.ps1                  # 当前分支 → 构建 → 备份 → 上传 → 重启 → 健康检查
    .\deploy.ps1 -MigrateDb       # 先备份并升级线上数据库（10 + 11），再部署
    .\deploy.ps1 -SkipGit         # 不执行 git fetch/checkout/pull
    .\deploy.ps1 -SkipBuild       # 用已有 war（会校验 war 内上传目录）
    .\deploy.ps1 -RestartOnly     # 只清理旧目录并重启
    .\deploy.ps1 -Branch main     # 指定分支
    .\deploy.ps1 -UploadPath /opt/senzhi/uploads/

  前置条件:
    1. 已运行 .\setup-ssh.ps1 并让队长把公钥加到服务器（免密 ssh/scp）
    2. 本机有 Git + JDK 9+ + Maven 3.8+（构建用；运行服务器 JDK 8+ 即可）
    3. 首次部署建议加 -MigrateDb，或手动执行 sql/10、sql/11

  说明:
    构建前脚本会把 db.properties 的 upload.store.path 临时改成服务器路径，
    构建结束（无论成功失败）都会还原源码文件，不需要手工改配置。
#>

param(
    [string]$Branch = "",
    [switch]$SkipGit,
    [switch]$SkipBuild,
    [switch]$RestartOnly,
    [switch]$MigrateDb,
    [string]$UploadPath = "/opt/senzhi/uploads/",
    [string]$DbPassword = "123456"
)

$PROJECT_ROOT = Split-Path -Parent $MyInvocation.MyCommand.Path
$WAR_NAME     = "senzhi-platform.war"
$LOCAL_WAR    = Join-Path $PROJECT_ROOT "ssm-skeleton\target\$WAR_NAME"
$DB_PROPS     = Join-Path $PROJECT_ROOT "ssm-skeleton\src\main\resources\db.properties"
$BUILT_PROPS  = Join-Path $PROJECT_ROOT "ssm-skeleton\target\senzhi-platform\WEB-INF\classes\db.properties"
$SQL_DIR      = Join-Path $PROJECT_ROOT "sql"

$TOMCAT       = "/opt/apache-tomcat-9.0.124"
$REMOTE_WAR   = "$TOMCAT/webapps/$WAR_NAME"
$REMOTE_APP   = "$TOMCAT/webapps/senzhi-platform"
$REMOTE_WORK  = "$TOMCAT/work/Catalina/localhost/senzhi-platform"
$BACKUP_DIR   = "/opt/backup/war"
$SERVER       = "root@47.114.123.218"
$URL          = "http://47.114.123.218:8080/senzhi-platform"

function Write-Step { param([string]$T) Write-Host ""; Write-Host "==== $T ====" -ForegroundColor Cyan }
function Write-OK   { param([string]$M) Write-Host "[OK] $M" -ForegroundColor Green }
function Write-Fail { param([string]$M) Write-Host "[FAIL] $M" -ForegroundColor Red }

function Run-Cmd {
    param([string]$Desc, [string]$Cmd)
    Write-Host "  > $Desc" -ForegroundColor DarkGray
    Invoke-Expression $Cmd 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "$Desc 失败 (exit=$LASTEXITCODE)"; exit 1 }
}

# ─── 0. SSH 免密预检 ───
Write-Step "检查 SSH 免密"
$sshResult = ssh -o BatchMode=yes -o StrictHostKeyChecking=accept-new -o ConnectTimeout=8 $SERVER "echo SSH_OK" 2>&1
if ($LASTEXITCODE -ne 0 -or (($sshResult -join " ") -notmatch "SSH_OK")) {
    Write-Fail "无法免密登录 $SERVER"
    Write-Host "  请先运行 .\setup-ssh.ps1，把公钥交给队长加到服务器后再试" -ForegroundColor Yellow
    exit 1
}
Write-OK "SSH 免密正常"

# ─── 只重启（紧急用）───
if ($RestartOnly) {
    Write-Step "紧急重启 Tomcat"
    Run-Cmd "清理旧目录" "ssh $SERVER `"rm -rf $REMOTE_APP $REMOTE_WORK`""
    Run-Cmd "重启 Tomcat" "ssh $SERVER `"systemctl restart senzhi-tomcat`""
    Write-OK "已发送重启命令，等待 20 秒..."
    Start-Sleep 20
    try {
        $code = (Invoke-WebRequest -Uri "$URL/page/login" -UseBasicParsing -TimeoutSec 15).StatusCode
        if ($code -eq 200) { Write-OK "服务已恢复  HTTP $code" }
        else { Write-Fail "HTTP $code" }
    } catch { Write-Fail "启动超时" }
    return
}

# ─── 1. 本机工具检查 ───
Write-Step "前置检查"
$need = @("ssh", "scp")
if (-not $SkipGit)   { $need += "git" }
if (-not $SkipBuild) { $need += @("java", "mvn") }
$missing = @()
foreach ($c in $need) {
    if (-not (Get-Command $c -ErrorAction SilentlyContinue)) { $missing += $c }
}
if ($missing.Count -gt 0) { Write-Fail "缺少: $($missing -join ', ')"; exit 1 }
Write-OK "本机工具齐全: $($need -join ' / ')"

# ─── 2. 拉取代码（默认当前分支）───
if (-not $SkipGit) {
    Write-Step "拉取代码"
    Push-Location $PROJECT_ROOT
    if ([string]::IsNullOrWhiteSpace($Branch)) {
        $current = git rev-parse --abbrev-ref HEAD 2>$null
        if ($current) { $Branch = ($current | Select-Object -First 1).Trim() }
    }
    if ([string]::IsNullOrWhiteSpace($Branch)) {
        Write-Fail "无法确定当前分支，请在 Git 仓库内运行或用 -Branch 指定"
        Pop-Location
        exit 1
    }
    Write-Host "  当前分支: $Branch" -ForegroundColor DarkGray
    git fetch origin 2>&1 | Out-Host
    git checkout $Branch 2>&1 | Out-Host
    git pull origin $Branch 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "git 拉取失败"; Pop-Location; exit 1 }
    Pop-Location
    Write-OK "代码已是最新"
} else {
    Write-OK "已跳过 git 操作（-SkipGit）"
}

# ─── 3. 数据库升级（可选）───
if ($MigrateDb) {
    Write-Step "备份并升级线上数据库"
    $sql10 = Join-Path $SQL_DIR "10-core-flow-upgrade.sql"
    $sql11 = Join-Path $SQL_DIR "11-deploy-upgrade.sql"
    foreach ($f in @($sql10, $sql11)) {
        if (-not (Test-Path $f)) { Write-Fail "缺少 SQL 文件: $f"; exit 1 }
    }

    $ts = Get-Date -Format "yyyyMMdd-HHmmss"
    ssh $SERVER "mkdir -p /opt/backup/sql" 2>&1 | Out-Host
    ssh $SERVER "MYSQL_PWD=$DbPassword mysqldump -uroot --single-transaction --routines --triggers senzhi_platform | gzip > /opt/backup/sql/senzhi_platform_$ts.sql.gz" 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "数据库备份失败，已中止"; exit 1 }
    Write-OK "数据库已备份: /opt/backup/sql/senzhi_platform_$ts.sql.gz"

    scp $sql10 $sql11 "${SERVER}:/opt/backup/sql/" 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "SQL 上传失败"; exit 1 }

    ssh $SERVER "MYSQL_PWD=$DbPassword mysql -uroot senzhi_platform < /opt/backup/sql/10-core-flow-upgrade.sql && MYSQL_PWD=$DbPassword mysql -uroot senzhi_platform < /opt/backup/sql/11-deploy-upgrade.sql" 2>&1 | Out-Host
    if ($LASTEXITCODE -ne 0) { Write-Fail "数据库升级失败"; exit 1 }
    Write-OK "数据库升级完成（10 + 11 均可重复执行）"
}

# ─── 4. 构建（临时注入服务器上传目录，结束后还原）───
Write-Step "Maven 构建 (skipTests)"
$buildError   = $null
$originalBytes = $null

Push-Location (Join-Path $PROJECT_ROOT "ssm-skeleton")
try {
    if (-not $SkipBuild) {
        if (-not (Test-Path $DB_PROPS)) { throw "找不到 $DB_PROPS" }

        $originalBytes = [System.IO.File]::ReadAllBytes($DB_PROPS)
        $text = [System.Text.Encoding]::UTF8.GetString($originalBytes)
        if ($text -notmatch '(?m)^upload\.store\.path=') { throw "db.properties 中没有 upload.store.path 行" }
        $replacement = '${k}' + $UploadPath
        $patched = [regex]::Replace($text, '(?m)^(?<k>upload\.store\.path=).*$', $replacement)
        [System.IO.File]::WriteAllText($DB_PROPS, $patched, [System.Text.UTF8Encoding]::new($false))
        Write-Host "  > 构建时上传目录: $UploadPath" -ForegroundColor DarkGray

        mvn clean package -DskipTests 2>&1 | Out-Host
        if ($LASTEXITCODE -ne 0) { throw "Maven 构建失败 (exit=$LASTEXITCODE)" }
        if (-not (Test-Path $LOCAL_WAR)) { throw "war 没生成: $LOCAL_WAR" }

        $sizeMB = [math]::Round((Get-Item $LOCAL_WAR).Length / 1MB, 1)
        Write-OK "构建完成  $WAR_NAME  ($sizeMB MB)"
    } else {
        if (-not (Test-Path $LOCAL_WAR)) { throw "war 不存在，去掉 -SkipBuild 先构建" }
        Write-OK "跳过构建，使用已有 war"
    }
}
catch {
    $buildError = $_.Exception.Message
}
finally {
    Pop-Location
    if ($null -ne $originalBytes) {
        [System.IO.File]::WriteAllBytes($DB_PROPS, $originalBytes)
        Write-Host "  > db.properties 已还原" -ForegroundColor DarkGray
    }
}
if ($buildError) { Write-Fail $buildError; exit 1 }

# ─── 5. 校验 war 内的上传目录 ───
if (-not (Test-Path $BUILT_PROPS)) {
    Write-Fail "找不到构建产物: $BUILT_PROPS"
    exit 1
}
$builtText = [System.IO.File]::ReadAllText($BUILT_PROPS)
if (-not $builtText.Contains("upload.store.path=$UploadPath")) {
    Write-Fail "war 内上传目录不是 $UploadPath（可能是旧 war），请去掉 -SkipBuild 重新构建"
    exit 1
}
Write-OK "war 内上传目录: $UploadPath"

# ─── 6. 备份旧 war + 上传新 war ───
Write-Step "备份旧 war + 上传新 war"
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
ssh $SERVER "mkdir -p $BACKUP_DIR" 2>&1 | Out-Host

$backupCmd = "if [ -f $REMOTE_WAR ]; then cp $REMOTE_WAR $BACKUP_DIR/${WAR_NAME}-$timestamp; echo '旧 war 已备份'; else echo '无旧 war 需要备份'; fi"
ssh $SERVER $backupCmd 2>&1 | Out-Host

Write-Host "  > 上传新 war..." -ForegroundColor DarkGray
scp $LOCAL_WAR "${SERVER}:${REMOTE_WAR}" 2>&1 | Out-Host
if ($LASTEXITCODE -ne 0) {
    Write-Fail "上传失败，检查 SSH 免密或网络"
    exit 1
}
Write-OK "上传完成"

# ─── 7. 清理旧文件 + 重启 ───
Write-Step "清理旧文件 + 重启 Tomcat"
ssh $SERVER "rm -rf $REMOTE_APP $REMOTE_WORK; systemctl restart senzhi-tomcat" 2>&1 | Out-Host
if ($LASTEXITCODE -ne 0) { Write-Fail "重启命令发送失败"; exit 1 }
Write-OK "已发送重启命令，等待启动..."
Start-Sleep 20

# ─── 8. 健康检查（最多重试 5 次）───
Write-Step "健康检查"
$code = 0
for ($i = 1; $i -le 5; $i++) {
    try {
        $code = (Invoke-WebRequest -Uri "$URL/page/login" -UseBasicParsing -TimeoutSec 10).StatusCode
        if ($code -eq 200) { break }
    } catch {
        $code = 0
    }
    if ($i -lt 5) { Write-Host "  第 $i 次检查未通过，5 秒后重试..." -ForegroundColor DarkGray; Start-Sleep 5 }
}

if ($code -eq 200) {
    Write-OK "部署成功! HTTP $code -> $URL/page/login"
    Write-Host ""
    Write-Host "默认账号:     superadmin / 123456"
    Write-Host "实时看日志:   ssh $SERVER tail -f $TOMCAT/logs/catalina.out"
    Write-Host "重启服务:     ssh $SERVER systemctl restart senzhi-tomcat"
    if (-not $MigrateDb) {
        Write-Host "提示: 首次部署若库还没升级，请执行 sql/10 与 sql/11（或下次加 -MigrateDb）" -ForegroundColor Yellow
    }
    Start-Process "$URL/page/login"
} else {
    Write-Fail "启动失败 (HTTP $code)，最近 60 行日志："
    ssh $SERVER "tail -n 60 $TOMCAT/logs/catalina.out 2>/dev/null || journalctl -u senzhi-tomcat -n 80 --no-pager"
    exit 1
}
