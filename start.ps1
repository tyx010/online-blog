param([ValidateSet('all','front','back','check')][string]$Mode='all')
$ErrorActionPreference='Stop'
Set-Location -LiteralPath $PSScriptRoot
function Test-BlogPort([int]$Port) {
    $client=New-Object Net.Sockets.TcpClient
    try { return ($client.ConnectAsync('127.0.0.1',$Port).Wait(700) -and $client.Connected) }
    catch { return $false } finally { $client.Dispose() }
}
$tools=@($PSScriptRoot, (Join-Path (Split-Path $PSScriptRoot) 'blog-learning'),'E:\online-blog\work\blog-learning')
$mvn=Get-Command mvn.cmd -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -First 1
$opts=@()
foreach($dir in $tools){
    $local=Join-Path $dir 'apache-maven-3.9.11\bin\mvn.cmd'
    if(Test-Path -LiteralPath $local){
        $mvn=$local
        $opts=@("-Dmaven.repo.local=$dir\m2")
        break
    }
}
if($Mode -eq 'check'){
    "Maven: $mvn"
    java -version
    node -v
    npm.cmd -v
    foreach($port in 3306,6379,8081,5173){"Port $port listening: $(Test-BlogPort $port)"}
    return
}
if($Mode -eq 'front'){
    $env:BLOG_DB_PASSWORD=$null
    $env:BLOG_JWT_SECRET=$null
    Set-Location frontend
    if(!(Test-Path 'node_modules\.bin\vite.cmd')){
        npm.cmd ci --no-audit --no-fund
        if($LASTEXITCODE){throw 'npm ci 失败'}
    }
    npm.cmd run dev
    exit $LASTEXITCODE
}
if(!$mvn){throw '找不到 Maven，请配置 mvn.cmd 或将发布版放在原 blog-learning 旁边。'}
if(Test-BlogPort 8081){throw '8081 已被占用。如果后端已启动，请使用 .\start.cmd front'}
if(!(Test-BlogPort 3306)){throw '请先启动 Windows MySQL 服务，再重试。'}
if(!(Test-BlogPort 6379)){Write-Warning "Redis 未监听。请在 Ubuntu 执行 sudo service redis-server start。后端可降级查询 MySQL。"}
if($Mode -eq 'all'){
    if(Test-BlogPort 5173){throw '5173 已被占用。如果前端已启动，请使用 .\start.cmd back'}
    Get-Command npm.cmd | Out-Null
}
if(!$env:BLOG_DB_PASSWORD){
    $pw=Read-Host '输入 MySQL 的 blog_app 密码（输入时隐藏）' -AsSecureString
    $env:BLOG_DB_PASSWORD=[Net.NetworkCredential]::new('',$pw).Password
}
if(!$env:BLOG_DB_PASSWORD){throw '缺少数据库密码'}
if(!$env:BLOG_JWT_SECRET){
    $bytes=New-Object byte[] 32
    $rng=[Security.Cryptography.RandomNumberGenerator]::Create()
    try {$rng.GetBytes($bytes)} finally {$rng.Dispose()}
    $env:BLOG_JWT_SECRET=[Convert]::ToBase64String($bytes)
    Write-Host '本次使用临时 JWT 密钥。重启后请重新登录。'
}
if($Mode -eq 'all'){
    Start-Process powershell.exe -ArgumentList ('-NoProfile -NoExit -ExecutionPolicy Bypass -File "' + $PSCommandPath + '" front') -WorkingDirectory $PSScriptRoot
}
Write-Host '后端启动完成后打开 http://127.0.0.1:5173/ 。在各窗口按 Ctrl+C 停止。'
& $mvn @opts 'spring-boot:run'
exit $LASTEXITCODE
