# 软件测试用例管理平台

基于 `Spring Boot 3 + Vue 3` 的测试管理系统，当前已实现：

- 用户登录与 JWT 认证
- 测试用例列表（分页、按项目/名称搜索）
- 新增/编辑/删除/复制用例
- 用例 Excel 导入导出（EasyExcel）

---

## 技术栈

### 后端
- Java 17
- Spring Boot 3.2.5
- Spring Security + JWT
- MyBatis-Plus
- MySQL 8.0
- Redis
- EasyExcel

### 前端
- Vue 3 (Composition API)
- Vue Router
- Pinia
- Axios
- Element Plus
- Vite

---

## 项目结构

```text
project_manage/
├─ backend/                 # Spring Boot 后端
├─ frontend/                # Vue 3 前端
└─ docs/sql/schema.sql      # 数据库初始化脚本
```

---

## 环境要求

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0
- Redis（建议启动）

---

## 快速启动

### 1. 初始化数据库

执行 `docs/sql/schema.sql`：

```sql
source D:/代码/project_manage/docs/sql/schema.sql;
```

脚本会自动：
- 创建数据库 `project_manage`
- 创建全部表结构
- 初始化管理员账号

默认管理员：
- 用户名：`admin`
- 密码：`Admin@123`

---

### 2. 启动后端

```bash
cd backend
mvn clean spring-boot:run
```

默认后端地址：
- `http://localhost:8080`
- 接口前缀：`/api`

> 默认数据库连接使用 `root/root`，如不一致可设置环境变量：
> `DB_HOST` `DB_PORT` `DB_NAME` `DB_USERNAME` `DB_PASSWORD`

---

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

默认前端地址：
- `http://localhost:5173`

---

### 4. 登录系统

打开浏览器访问：
- `http://localhost:5173`

使用管理员账号登录：
- 用户名：`admin`
- 密码：`Admin@123`

---

## 当前已实现接口（核心）

### 认证
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/info`

### 项目
- `GET /api/projects`（供用例筛选下拉）

### 测试用例
- `GET /api/test-cases`（分页+条件搜索）
- `POST /api/test-cases`（新增）
- `PUT /api/test-cases/{id}`（编辑）
- `DELETE /api/test-cases/{id}`（删除）
- `POST /api/test-cases/{id}/copy`（复制）
- `GET /api/test-cases/export`（导出 Excel）
- `POST /api/test-cases/import`（导入 Excel）

---

## 常见问题

### 1) 后端启动失败（数据库连接错误）
请检查 MySQL 是否启动、账号密码是否正确，并确认 `project_manage` 库已创建。

### 2) 前端请求 401
请先登录，检查浏览器 `localStorage` 是否存在 `token`。

### 3) 导入 Excel 失败
请确认文件格式为 `.xlsx/.xls`，并至少包含有效用例标题。

---

## 后续建议

- 增加导入模板下载功能
- 增加项目、用例、缺陷的权限粒度控制
- 增加接口文档（Swagger/OpenAPI）
- 增加 Docker 一键部署
