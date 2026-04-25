# README-部署版（Windows）

本文档用于把 `软件测试用例管理平台` 部署到服务器并对外提供访问。

---

## 1. 部署架构建议

- `backend`：Spring Boot（端口 `8080`）
- `frontend`：Vite 打包后的静态文件，由 Nginx 托管
- `MySQL`：业务数据库
- `Redis`：缓存/会话扩展
- `Nginx`：统一入口，转发 `/api` 到后端

---

## 2. 服务器环境准备

建议环境：

- Windows Server 2019/2022
- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0
- Redis 6+
- Nginx（Windows 版）

---

## 3. 数据库初始化

在 MySQL 执行：

```sql
source D:/代码/project_manage/docs/sql/schema.sql;
```

默认管理员：

- 用户名：`admin`
- 密码：`Admin@123`

---

## 4. 后端打包与运行

### 4.1 打包

```bash
cd backend
mvn clean package -DskipTests
```

打包产物：

- `backend/target/project-manage-backend-1.0.0.jar`

### 4.2 运行（推荐使用环境变量）

PowerShell 示例：

```powershell
$env:DB_HOST="127.0.0.1"
$env:DB_PORT="3306"
$env:DB_NAME="project_manage"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="root"
$env:REDIS_HOST="127.0.0.1"
$env:REDIS_PORT="6379"
$env:JWT_SECRET="请改成你自己的高强度密钥"

java -jar .\target\project-manage-backend-1.0.0.jar
```

后台默认监听：

- `http://127.0.0.1:8080/api`

---

## 5. 前端打包

```bash
cd frontend
npm install
npm run build
```

构建产物目录：

- `frontend/dist`

---

## 6. Nginx 配置（关键）

编辑 `nginx/conf/nginx.conf`，增加站点配置：

```nginx
server {
    listen       80;
    server_name  localhost;

    # 前端静态资源目录（改成你的实际路径）
    root   D:/代码/project_manage/frontend/dist;
    index  index.html;

    # Vue Router history 模式
    location / {
        try_files $uri $uri/ /index.html;
    }

    # 后端 API 代理
    location /api/ {
        proxy_pass         http://127.0.0.1:8080/api/;
        proxy_http_version 1.1;
        proxy_set_header   Host $host;
        proxy_set_header   X-Real-IP $remote_addr;
        proxy_set_header   X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header   X-Forwarded-Proto $scheme;
    }
}
```

重启 Nginx：

```bash
nginx -s reload
```

---

## 7. 访问验证

浏览器访问：

- `http://服务器IP/`

验证点：

1. 首页可打开
2. 可登录（admin / Admin@123）
3. 用例列表可分页查询
4. 新增、复制、导入导出功能可用

---

## 8. 生产环境建议

1. **修改 JWT 密钥**（必须）
2. **修改数据库默认密码**
3. **Nginx 增加 HTTPS**（证书）
4. **限制 CORS 来源**，不要长期 `*`
5. **日志分级与归档**（info/warn/error 分离）
6. **定期备份 MySQL 数据**

---

## 9. 常见问题排查

### 9.1 页面空白 / 刷新 404
- 原因：Nginx 未配置 `try_files`。
- 解决：确认 `location / { try_files $uri $uri/ /index.html; }`。

### 9.2 接口 502
- 原因：后端未启动或端口不通。
- 解决：先本地访问 `http://127.0.0.1:8080/api/auth/login`。

### 9.3 登录 401
- 原因：Token 失效或请求未带 `Authorization`。
- 解决：重新登录，检查浏览器 `localStorage` 的 `token`。

### 9.4 导入 Excel 失败
- 原因：格式不正确或缺少必要字段（如标题）。
- 解决：检查文件后重新导入。

---

## 10. 可选：开机自启动

Windows 可通过“任务计划程序”配置：

- 开机后执行后端启动脚本（`java -jar ...`）
- 开机后执行 Nginx 启动命令

建议把启动命令写入 `.bat` 脚本统一维护。
