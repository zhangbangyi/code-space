# 给「热门标签」灌入初始数据
#
# 背景：tags / article_tags 两张表由 auto-table 自动建立，但发布文章时才会写入数据。
# 本脚本把原先硬编码在首页的 6 个标签写入 tags 表，并为现有测试文章建立关联，
# 使得 GET /tag/hot 立刻能返回真实数据。
#
# 用法：
#   pwsh -File LogHome/scripts/seed-tags.ps1
#
# 可重复执行：标签按 name 去重，关联按 (article_id, tag_id) 去重，重复运行不会产生脏数据。

param(
    [string]$Mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe',
    [string]$DbHost = '127.0.0.1',
    [int]$Port = 3306,
    [string]$User = 'root',
    [string]$Password = '123456',
    [string]$Database = 'blogdb_test'
)


if (-not (Test-Path $Mysql)) {
    throw "找不到 mysql 客户端：$Mysql，请用 -Mysql 参数指定路径。"
}

# 与首页原先硬编码的标签保持一致；历史上被软删除的同名标签一并恢复
$tagSeed = @'
UPDATE tags SET deleted = 0, updated_at = NOW()
WHERE deleted <> 0 AND name IN ('React', 'TypeScript', 'UI 设计', 'Node.js', '云开发', '微信小程序');

INSERT IGNORE INTO tags (name, created_at, updated_at, deleted) VALUES
('React',      NOW(), NOW(), 0),
('TypeScript', NOW(), NOW(), 0),
('UI 设计',     NOW(), NOW(), 0),
('Node.js',    NOW(), NOW(), 0),
('云开发',      NOW(), NOW(), 0),
('微信小程序',   NOW(), NOW(), 0);
'@

# 为现有测试文章建立标签关联（article_id, tag_id），可重复执行；
# 历史上被软删除的同一组合会被恢复，避免 article_tags 里留下 deleted=1 的残留
$linkSeed = @'
UPDATE article_tags SET deleted = 0, updated_at = NOW()
WHERE deleted <> 0
  AND (article_id, tag_id) IN (
    (1,1),(1,2),(2,1),(2,2),(2,5),(3,2),(3,5),(3,6),(4,4),(4,6),
    (5,3),(5,4),(6,1),(6,2),(6,5),(7,2),(7,3),(7,6),(8,3),(8,5),
    (9,1),(9,2),(9,4)
  );

INSERT INTO article_tags (article_id, tag_id, created_at, updated_at, deleted)
SELECT s.article_id, s.tag_id, NOW(), NOW(), 0
FROM (
  SELECT 1 AS article_id, 1 AS tag_id UNION ALL
  SELECT 1, 2 UNION ALL
  SELECT 2, 1 UNION ALL
  SELECT 2, 2 UNION ALL
  SELECT 2, 5 UNION ALL
  SELECT 3, 2 UNION ALL
  SELECT 3, 5 UNION ALL
  SELECT 3, 6 UNION ALL
  SELECT 4, 4 UNION ALL
  SELECT 4, 6 UNION ALL
  SELECT 5, 3 UNION ALL
  SELECT 5, 4 UNION ALL
  SELECT 6, 1 UNION ALL
  SELECT 6, 2 UNION ALL
  SELECT 6, 5 UNION ALL
  SELECT 7, 2 UNION ALL
  SELECT 7, 3 UNION ALL
  SELECT 7, 6 UNION ALL
  SELECT 8, 3 UNION ALL
  SELECT 8, 5 UNION ALL
  SELECT 9, 1 UNION ALL
  SELECT 9, 2 UNION ALL
  SELECT 9, 4
) s
JOIN tags t ON t.id = s.tag_id
JOIN article a ON a.id = s.article_id AND a.deleted = 0
WHERE NOT EXISTS (
  SELECT 1 FROM article_tags x WHERE x.article_id = s.article_id AND x.tag_id = s.tag_id
);
'@

$tempFiles = @()
try {
    foreach ($seed in @($tagSeed, $linkSeed)) {
        $file = Join-Path ([IO.Path]::GetTempPath()) ("seed-tags-" + [guid]::NewGuid().ToString('N') + ".sql")
        [IO.File]::WriteAllText($file, $seed, (New-Object Text.UTF8Encoding($false)))
        $tempFiles += $file

        # mysql 客户端总会在 stderr 输出 "Using a password" 警告，且 PowerShell 会把原生命令的
        # stderr 当成 NativeCommandError，所以这里以退出码为准，不用 $ErrorActionPreference
        $output = & $Mysql --default-character-set=utf8mb4 -h $DbHost -P $Port -u $User "-p$Password" $Database `
            -e "source $($file -replace '\\','/')" 2>&1
        if ($LASTEXITCODE -ne 0) {
            $detail = ($output | Where-Object { $_ -notmatch 'Using a password' }) -join "`n"
            throw "灌数据失败（退出码 $LASTEXITCODE）：`n$detail"
        }
    }

    $summary = & $Mysql --default-character-set=utf8mb4 -h $DbHost -P $Port -u $User "-p$Password" -N -B `
        -e "select t.id, t.name, count(at.article_id) from $Database.tags t left join $Database.article_tags at on at.tag_id = t.id and at.deleted = 0 where t.deleted = 0 group by t.id, t.name order by 3 desc, t.id asc;" 2>$null

    Write-Host '标签灌入完成，当前热门标签（名称 关联文章数）：'
    $summary | ForEach-Object { Write-Host "  $_" }
}
finally {
    $tempFiles | ForEach-Object { Remove-Item $_ -Force -ErrorAction SilentlyContinue }
}
