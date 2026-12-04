<#
  森知平台 首次配置 SSH 免密登录
  作用：让本机可以免密 ssh / scp 到 root@47.114.123.218

  用法：
    .\setup-ssh.ps1

  步骤：
    1. 检查或生成本机 SSH key（ed25519）
    2. 打印公钥，交给队长加到服务器
    3. 用 BatchMode 测试免密是否生效
    4. 成功后直接运行 .\deploy.ps1
#>

$SERVER   = "root@47.114.123.218"
$KEY_PATH = "$env:USERPROFILE\.ssh\id_ed25519"

Write-Host "==== 森知平台 SSH 免密配置 ====" -ForegroundColor Cyan
Write-Host ""

if (-not (Get-Command ssh -ErrorAction SilentlyContinue)) {
    Write-Host "[FAIL] 找不到 ssh 命令。Windows 请在「设置 → 应用 → 可选功能」中安装 OpenSSH 客户端。" -ForegroundColor Red
    exit 1
}

# ─── 1. 检查/生成 key ───
if (Test-Path "$KEY_PATH.pub") {
    Write-Host "[1] 已存在 SSH key: $KEY_PATH" -ForegroundColor Green
} else {
    Write-Host "[1] 生成新的 SSH key (ed25519)..." -ForegroundColor Yellow
    if (-not (Test-Path "$env:USERPROFILE\.ssh")) {
        New-Item -ItemType Directory "$env:USERPROFILE\.ssh" | Out-Null
    }
    ssh-keygen -t ed25519 -f $KEY_PATH -N '""' -C "$env:USERNAME@$env:COMPUTERNAME" 2>&1 | Out-Host
    if (-not (Test-Path "$KEY_PATH.pub")) {
        Write-Host "  [FAIL] SSH key 生成失败" -ForegroundColor Red
        exit 1
    }
    Write-Host "  [OK] 已生成" -ForegroundColor Green
}

# ─── 2. 显示公钥 ───
$pub = (Get-Content "$KEY_PATH.pub" -Raw).Trim()
Write-Host ""
Write-Host "[2] 你的公钥（复制下面这一整行）：" -ForegroundColor Yellow
Write-Host ""
Write-Host $pub -ForegroundColor White -BackgroundColor DarkGray
Write-Host ""
Write-Host "  交给队长，在服务器上执行：" -ForegroundColor Gray
Write-Host "    mkdir -p /root/.ssh && chmod 700 /root/.ssh" -ForegroundColor Gray
Write-Host "    echo '$pub' >> /root/.ssh/authorized_keys" -ForegroundColor Gray
Write-Host "    chmod 600 /root/.ssh/authorized_keys" -ForegroundColor Gray
Write-Host ""

# ─── 3. 测试免密 ───
Write-Host "[3] 测试免密连接 $SERVER ..." -ForegroundColor Cyan
$result = ssh -o BatchMode=yes -o StrictHostKeyChecking=accept-new -o ConnectTimeout=8 $SERVER "echo SSH_OK" 2>&1
if ($LASTEXITCODE -eq 0 -and (($result -join " ") -match "SSH_OK")) {
    Write-Host ""
    Write-Host "[OK] 免密登录已可用" -ForegroundColor Green
    Write-Host "下一步：.\deploy.ps1" -ForegroundColor Cyan
    Write-Host "首次部署且线上库未升级时：.\deploy.ps1 -MigrateDb" -ForegroundColor Cyan
} else {
    Write-Host ""
    Write-Host "[!] 免密还没配好（或队长还没加公钥）" -ForegroundColor Yellow
    Write-Host "    BatchMode 输出：" -ForegroundColor Gray
    $result | ForEach-Object { Write-Host "    $_" -ForegroundColor DarkGray }
    Write-Host ""
    Write-Host "  确认：公钥已写入 /root/.ssh/authorized_keys，且服务器 sshd 允许 PubkeyAuthentication。" -ForegroundColor Gray
    exit 1
}
