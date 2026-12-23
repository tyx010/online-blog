# 在线博客管理系统

Java 17 / Spring Boot 3.5.8 / MyBatis / MySQL 8.4 / Redis / Vue 3 + Vite。用于本地课程演示。

## Windows 快速启动

1. 安装 JDK 17、Node.js 22.12+ 或 24、Maven 3.9、MySQL 8 和 Redis。脚本会优先复用项目本地或相邻 blog-learning 目录里的 apache-maven-3.9.11 和 m2，也支持 PATH 中的 mvn.cmd。
2. 已有 blog_learning 库和 blog_app 账号可直接使用。全新机器请先按下面的步骤建库。
3. 打开 Ubuntu，执行 `sudo service redis-server start`，再执行 `redis-cli ping`，应该显示 PONG。确认 Windows 的 MySQL 服务已启动。
4. 解压到独立目录，双击 start.cmd。输入 MySQL 账号 blog_app 的密码。首次启动需要联网下载依赖。等待后端出现 Started BlogApplication，前端出现 Local，再打开 http://127.0.0.1:5173/ 。
5. 前后端各自占用一个终端，分别按 Ctrl+C 停止。不要与旧项目同时运行。两个版本默认连接相同数据库，修改文章会影响原有数据。

在项目根目录的 PowerShell 也可以分别执行以下命令。

~~~powershell
.\start.cmd check
.\start.cmd back
.\start.cmd front
~~~

check 仅检查工具和端口。back 与 front 在两个不同终端分别运行。8081 是后端，5173 是前端，Vite 将 /api 转发到 8081。看到 502 或代理错误时请先确认后端已启动。6379 未监听时请检查 WSL 中的 Redis。脚本不会自动修改系统服务。

脚本读取 BLOG_DB_PASSWORD，未设置时会隐藏输入。未设置 BLOG_JWT_SECRET 时会为本次运行生成临时随机密钥，重启后旧 JWT 失效。需要固定密钥时在本机以安全方式设置这个环境变量，使用至少 32 字节随机值。不要将密钥、密码或 JWT 写入 Git。Vue 登录信息保存在内存中，刷新后需要重新登录。

## 首次建库

在项目根目录启动 `mysql -u root -p`，进入 mysql> 后执行以下 SQL。请先替换密码占位内容。已有账号跳过 CREATE USER。schema.sql 只创建缺失表，不迁移旧表。

~~~sql
SOURCE database/schema.sql
CREATE USER 'blog_app'@'127.0.0.1' IDENTIFIED BY 'REPLACE_WITH_YOUR_OWN_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON blog_learning.* TO 'blog_app'@'127.0.0.1';
~~~

注册自己的账号，用户名为 3 到 32 位字母、数字或下划线，密码至少 8 位且最多 72 个 UTF-8 字节。初始角色为 USER。如需首位管理员，在本机用数据库管理员账号确认账号归属后执行以下 SQL，并重新登录。仓库不附带预置用户和密码。

~~~sql
UPDATE blog_learning.users SET role='ADMIN' WHERE username='替换为你自己的用户名';
~~~

## 源码导读

- src/main/java/blog/controller 接收请求，service 执行业务，dao 用 MyBatis 访问数据库。common 提供 Result 和异常映射。
- auth 负责签发两小时 JWT、验证用户及查询最新角色。后台 /api/admin/** 只允许管理员。评论删除检查作者或管理员身份。
- frontend/src/App.vue 包含登录、文章、分类与评论界面。
- 默认首页用 blog:articles:home 缓存 120 秒。读写锁允许并发缓存命中，重建时二次检查。写库成功后删缓存，删除失败后绕过旧值并重试。锁仅作用于单个 Java 实例。
- database/schema.sql 依据课程数据库建表输出整理。文章按 (category_id,id) 建索引，评论按 (article_id,id) 建索引。删除文章会级联删除评论。

## 第 12 课验收

在根目录执行 `mvn test` 或调用本地 Maven 的 mvn.cmd test。测试使用模拟 DAO 和 Redis，不需要数据库账号。前端在 frontend 下执行 `npm.cmd ci` 和 `npm.cmd run build`。

启动后在 PowerShell 依次验证以下只读请求。

~~~powershell
curl.exe -i http://127.0.0.1:8081/api/hello
curl.exe -i http://127.0.0.1:5173/api/articles
curl.exe -i http://127.0.0.1:8081/api/articles/abc
curl.exe -i 'http://127.0.0.1:8081/api/articles?page=0'
~~~

依次期望 200、200、400、400。第二条同时验证 Vite 代理和文章查询。请求首页后在 Ubuntu 执行 `redis-cli TTL blog:articles:home` 查看剩余秒数。

使用独立测试库进行写入验收。管理员创建分类和文章，普通用户发表评论，另一普通用户应无法删除该评论，原作者可删除。管理员修改文章后重新加载首页应看到新标题。删除仍含文章的分类应返回 409，删除测试文章后才能删除该分类。前端会自动刷新列表，想观察缓存删除需在写入和再次读取之间检查。

## 限制

本项目以单机课程演示为目标。没有多实例缓存协调、主动撤销 JWT 或自动续期。测试替代了外部数据源，不能证明真实数据库约束或 Redis 网络行为。
