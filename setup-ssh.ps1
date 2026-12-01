<# 
  第一次配 SSH 免密登录
  作用: 让你电脑能免密码 ssh/scp root@47.114.123.218

  步骤:
    1. 检查本地有没有 SSH key
    2. 没有就生成一个
    3. 把公钥内容显示出来，复制 → 粘到服务器 authorized_keys
    4. 测试连通性

  注意: 服务器需要队长给你加公钥，或者你知道服务器 root 密码也行
#>

$SERVER = "root@47.114.123.218"
$KEY_PATH = "$env:USERPROFILE\.ssh\id_ed25519"

Write-Host "==== SSH 免密登录配置 ====" -ForegroundColor Cyan
Write-Host ""

# 1. 检查已有 key
if (Test-Path "$KEY_PATH.pub") {
    Write-Host "[1] 发现已有 SSH key: $KEY_PATH" -ForegroundColor Green
} else {
    Write-Host "[1] 生成新的 SSH key (id_ed25519)..." -ForegroundColor Yellow
    if (-not (Test-Path "$env:USERPROFILE\.ssh")) { New-Item -ItemType Directory "$env:USERPROFILE\.ssh" | Out-Null }
    ssh-keygen -t ed25519 -f $KEY_PATH -N '""' -C "$env:USERNAME@$env:COMPUTERNAME" 2>&1 | Out-Host
    Write-Host "  ✅ 已生成" -ForegroundColor Green
}

# 2. 显示公钥
$pub = Get-Content "$KEY_PATH.pub"
Write-Host ""
Write-Host "[2] 你的公钥 (复制下面这一整行):" -ForegroundColor Yellow
Write-Host ""
Write-Host $pub -ForegroundColor White -BackgroundColor DarkGray
Write-Host ""

# 3. 尝试测试是否已经通了
Write-Host "[3] 测试免密连接..." -ForegroundColor Cyan
$result = ssh $SERVER "echo 'SSH_OK'" 2>&1
if ($LASTEXITCODE -eq 0 -and $result -match "SSH_OK") {
    Write-Host "  ✅ 免密登录已经可用，直接跑 ./deploy.ps1 就行!" -ForegroundColor Green
} else {
    Write-Host "  ⚠️  免密登录还没配好" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "  两种解决方式:" -ForegroundColor White
    Write-Host ""
    Write-Host "  方式 A (推荐): 把上面的公钥发给队长，让他执行:"
    Write-Host "      echo '$pub' >> /root/.ssh/authorized_keys" -ForegroundColor Gray
    Write-Host ""
    Write-Host "  方式 B (知道服务器密码): 直接在 PowerShell 里输一次密码"
    Write-Host "      ssh root@47.114.123.218        # 输密码登录一次"
    Write-Host "      scp root@47.114.123.218:       # 输密码 scp 一次"
    Write-Host "      之后 PowerShell 会记住密码（Windows Credential Manager）" -ForegroundColor Gray
}
