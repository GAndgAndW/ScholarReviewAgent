# DeepResearch Agents 接口文档

> 项目标识：deep-research-agents
> 版本：v1.5.0
> 更新日期：2026-12-19
> 说明：维护 REST API、接口约定、请求/响应契约与调试方式。

## 1. 接口文档依赖

### 1.1 Java MVC 服务

适用于 `orchestrator`、`tool-service`、`data-service`、`export-service`：

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.10.1</version>
</dependency>
```

### 1.2 Java WebFlux 服务

适用于 `gateway`：

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webflux-ui</artifactId>
    <version>2.10.1</version>
</dependency>
```

### 1.3 Python Agent Worker

`agent-worker` 已调整为 Python 服务，不再使用 SpringDoc WebMVC。

Python Agent Worker 使用 FastAPI 或等价框架维护自身 OpenAPI 文档：

```text
/openapi.json
/docs
```

跨语言接口契约使用 OpenAPI、JSON Schema 或 Protobuf 定义，Java 与 Python 之间的长流程通过 RabbitMQ 交互，短时调用通过 REST 或 gRPC 交互。

### 1.4 访问地址

| 用途 | 地址 |
| --- | --- |
| Gateway Swagger UI | `http://{host}:8080/swagger-ui/index.html` |
| Gateway OpenAPI JSON | `http://{host}:8080/v3/api-docs` |
| Python Agent Worker OpenAPI JSON | `http://{agent-worker-host}:{agent-worker-port}/openapi.json` |
| Python Agent Worker Docs | `http://{agent-worker-host}:{agent-worker-port}/docs` |

---

## 2. 通用约定

### 2.1 Base URL

```text
http://{host}:8080/deep/research
```

示例：

```text
POST http://{host}:8080/deep/research/auth/login
```

Java 服务内部直连通过 Nacos 服务名 + OpenFeign 调用，不经过 Gateway。

Java 与 Python Agent Worker 之间按契约交互：

- 长流程任务通过 RabbitMQ 事件传递
- 短时推理通过 REST 或 gRPC 调用
- `taskId`、`topicId`、`userId`、`traceId`、`requestId` 必须透传
- Python Agent Worker 不直接写业务库，结果统一通过 Java 服务落库

---

### 2.2 统一响应结构 `Result<T>`

统一响应包装类类名固定为 `Result<T>`，不改为 `ResultVo<T>`。

`data` 字段中封装的业务响应对象必须以 `Vo` 结尾，例如：

```text
Result<LoginResponseVo>
Result<TopicVo>
Result<Void>
```

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {}
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 响应码，`0` 表示成功 | string | `"0"` |
| `message` | 响应说明 | string | `"ok"` |
| `data` | 业务响应数据；无数据时为 `null` 或空对象 | object / null | `{}` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "用户名或密码错误",
  "data": null
}
```

#### 失败响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 业务错误码，字符串类型 | string | `"40101"` |
| `message` | 错误说明 | string | `"用户名或密码错误"` |
| `data` | 失败时固定为 `null` | null | `null` |

> 后续所有接口的失败响应字段含义均以本表为准，各接口仅列举具体错误码示例。

---

### 2.3 分页响应结构 `PageVo<T>`

#### 示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 26,
    "pages": 3,
    "items": []
  }
}
```

#### 字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.page` | 当前页码，从 1 开始 | number | `1` |
| `data.size` | 每页条数 | number | `10` |
| `data.total` | 总记录数 | number | `26` |
| `data.pages` | 总页数 | number | `3` |
| `data.items` | 当前页数据列表 | array | `[]` |

---

### 2.4 请求约定

| 项目 | 约定 |
| --- | --- |
| Content-Type | `application/json;charset=UTF-8` |
| 鉴权 | `Authorization: Bearer {JWT}` |
| 分页 | `page` 从 1 开始，`size`，`sort` |
| 时间 | `yyyy-MM-dd HH:mm:ss.SSSSSS xxx` UTC 偏移量格式，例如 `2026-12-05 10:00:00.000000 +00:00` |
| 幂等 | 创建任务、创建导出任务可传 `Idempotency-Key` |
| 响应码 | 字符串类型 |
| 语言 | 中文响应，错误码使用数字字符串 |

---

### 2.5 错误码

| 错误码 | 含义 |
| --- | --- |
| `"0"` | 成功 |
| `"40001"` | 参数校验失败 |
| `"40101"` | 未登录或 Token 失效 |
| `"40301"` | 无权限访问资源 |
| `"40401"` | 资源不存在 |
| `"40901"` | 任务状态冲突 |
| `"42901"` | 外部接口限流 |
| `"50001"` | 服务内部错误 |
| `"50002"` | 模型调用失败 |
| `"50003"` | 工具调用失败 |
| `"50004"` | 用户凭据无效 |
| `"50005"` | 导出失败 |

---

### 2.6 枚举约定

#### 任务状态

```text
CREATED、PLANNING、RETRIEVING、EVALUATING、READING、FUSING、WRITING、VALIDATING、COMPLETED、RETRYING、FAILED、CANCELLED
```

#### 导出格式

```text
MD、TXT、DOCX、PDF
```

未指定导出格式时默认 `PDF`。

#### 资料类型

```text
AUTHORITATIVE、OPEN_ACADEMIC、WEB、PDF
```

#### 凭据状态

```text
ACTIVE、INVALID、DISABLED
```

#### 证据校验状态

```text
UNVERIFIED、PASSED、DOUBT
```

---

## 3. 认证与用户

### 3.1 用户登录

```text
POST /deep/research/auth/login
```

#### 请求示例

```json
{
  "username": "researcher",
  "password": "123456"
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `username` | 用户登录名 | string | 是 | `"researcher"` |
| `password` | 用户密码 | string | 是 | `"123456"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "userInfo": {
      "id": "1001",
      "username": "researcher",
      "displayName": "研究员",
      "email": "researcher@example.com",
      "role": "USER",
      "status": "ACTIVE"
    }
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.accessToken` | JWT 访问令牌 | string | `"eyJhbGci..."` |
| `data.tokenType` | Token 类型 | string | `"Bearer"` |
| `data.expiresIn` | Token 有效期，单位秒 | number | `86400` |
| `data.userInfo` | 当前登录用户基础信息 | object | - |
| `data.userInfo.id` | 用户 ID | string | `1001` |
| `data.userInfo.username` | 登录名 | string | `"researcher"` |
| `data.userInfo.displayName` | 显示名称 | string | `"研究员"` |
| `data.userInfo.email` | 邮箱 | string | `"researcher@example.com"` |
| `data.userInfo.role` | 用户角色 | string | `"USER"` |
| `data.userInfo.status` | 用户状态 | string | `"ACTIVE"` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "用户名或密码错误",
  "data": null
}
```

#### 失败场景

| 场景 | code | message |
| --- | --- | --- |
| 参数为空 | `"40001"` | 参数校验失败 |
| 用户名或密码错误 | `"40101"` | 用户名或密码错误 |
| 账号禁用 | `"40301"` | 账号已被禁用 |
| 服务异常 | `"50001"` | 服务内部错误 |

---

### 3.2 用户登出

```text
POST /deep/research/auth/logout
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "loggedOut": true
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.loggedOut` | 是否登出成功 | boolean | `true` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "无效凭证，请重新登录",
  "data": null
}
```

#### 失败响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 业务错误码 | string | `"40101"` |
| `message` | 错误说明 | string | `"无效凭证，请重新登录"` |
| `data` | 失败时固定为 `null` | null | `null` |

#### 失败场景

| 场景 | code | message |
| --- | --- | --- |
| Token 无效 | `"40101"` | 无效凭证，请重新登录 |
| Token 已过期 | `"40101"` | 登录已过期，请重新登录 |
| Token 已登出 | `"40101"` | 登录已过期，请重新登录 |
| 服务异常 | `"50001"` | 服务内部错误 |

---

### 3.3 获取当前用户

```text
GET /deep/research/users/me
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "username": "researcher",
    "displayName": "研究员",
    "email": "researcher@example.com",
    "role": "USER",
    "status": "ACTIVE"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 用户 ID | string | `1001` |
| `data.username` | 登录名 | string | `"researcher"` |
| `data.displayName` | 显示名称 | string | `"研究员"` |
| `data.email` | 邮箱 | string | `"researcher@example.com"` |
| `data.role` | 用户角色 | string | `"USER"` |
| `data.status` | 用户状态 | string | `"ACTIVE"` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "无效凭证，请重新登录",
  "data": null
}
```

#### 失败响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 业务错误码 | string | `"40101"` |
| `message` | 错误说明 | string | `"无效凭证，请重新登录"` |
| `data` | 失败时固定为 `null` | null | `null` |

#### 失败场景

| 场景 | code | message |
| --- | --- | --- |
| Token 无效 | `"40101"` | 无效凭证，请重新登录 |
| Token 已过期 | `"40101"` | 登录已过期，请重新登录 |
| Token 已登出 | `"40101"` | 登录已过期，请重新登录 |
| 用户身份上下文无效 | `"40101"` | 用户身份上下文无效 |
| 用户不存在 | `"40401"` | 用户不存在 |
| 服务异常 | `"50001"` | 服务内部错误 |

---

### 3.4 更新用户资料

```text
PUT /deep/research/users/me/profile
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "body": {
    "displayName": "高级研究员",
    "email": "senior@example.com"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `body.displayName` | 用户显示名称 | string | 否 | `"高级研究员"` |
| `body.email` | 用户邮箱 | string | 否 | `"senior@example.com"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "username": "researcher",
    "displayName": "高级研究员",
    "email": "senior@example.com",
    "role": "USER",
    "status": "ACTIVE"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 用户 ID | string | `1001` |
| `data.username` | 登录名 | string | `"researcher"` |
| `data.displayName` | 显示名称 | string | `"高级研究员"` |
| `data.email` | 邮箱 | string | `"senior@example.com"` |
| `data.role` | 用户角色 | string | `"USER"` |
| `data.status` | 用户状态 | string | `"ACTIVE"` |

#### 失败响应示例

```json
{
  "code": "40001",
  "message": "参数校验失败",
  "data": null
}
```

#### 失败响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 业务错误码 | string | `"40001"` |
| `message` | 错误说明 | string | `"参数校验失败"` |
| `data` | 失败时固定为 `null` | null | `null` |

#### 失败场景

| 场景 | code | message |
| --- | --- | --- |
| Token 无效 | `"40101"` | 无效凭证，请重新登录 |
| Token 已过期 | `"40101"` | 登录已过期，请重新登录 |
| Token 已登出 | `"40101"` | 登录已过期，请重新登录 |
| 用户身份上下文无效 | `"40101"` | 用户身份上下文无效 |
| 用户不存在 | `"40401"` | 用户不存在 |
| 参数校验失败 | `"40001"` | 参数校验失败 |
| 服务异常 | `"50001"` | 服务内部错误 |

---

### 3.5 修改账户名与密码

```text
PUT /deep/research/users/me/account
```

该接口用于修改当前用户的登录账户名和登录密码，属于登录凭据变更接口，与 3.4 更新用户资料不同

约束：

- 必须携带有效 JWT
- 必须提供当前密码用于二次确认
- 新账户名与新密码至少修改一项
- 新账户名全局唯一
- 新密码不得与原密码相同
- `confirmPassword` 仅用于前端二次确认，不提交到后端
- 成功后当前 Token 立即失效，用户需要使用新账户名和新密码重新登录
- 任何情况下都不返回密码或密码哈希

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "body": {
    "currentPassword": "old-password",
    "newUsername": "new_researcher",
    "newPassword": "new-password-123"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `body.currentPassword` | 当前登录密码 | string | 是 | `"old-password"` |
| `body.newUsername` | 新登录账户名 | string | 否 | `"new_researcher"` |
| `body.newPassword` | 新登录密码 | string | 否 | `"new-password-123"` |

字段校验规则：

| 字段 | 规则 |
| --- | --- |
| `currentPassword` | 不能为空，必须与当前密码哈希匹配 |
| `newUsername` | 长度 3 到 64，允许字母、数字、下划线、点、连字符，全局唯一 |
| `newPassword` | 长度 8 到 64，必须包含字母和数字 |
| `newUsername` / `newPassword` | 至少提供一个 |

前端需要在提交前自行完成确认密码校验，但 `confirmPassword` 不属于本接口请求字段，后端不接收该参数

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "username": "new_researcher",
    "displayName": "研究员",
    "email": "researcher@example.com",
    "role": "USER",
    "status": "ACTIVE"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 用户 ID | string | `1001` |
| `data.username` | 更新后的登录账户名 | string | `"new_researcher"` |
| `data.displayName` | 显示名称 | string | `"研究员"` |
| `data.email` | 邮箱 | string | `"researcher@example.com"` |
| `data.role` | 用户角色 | string | `"USER"` |
| `data.status` | 用户状态 | string | `"ACTIVE"` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "当前密码错误",
  "data": null
}
```

#### 失败响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 业务错误码 | string | `"40101"` |
| `message` | 错误说明 | string | `"当前密码错误"` |
| `data` | 失败时固定为 `null` | null | `null` |

#### 失败场景

| 场景 | code | message |
| --- | --- | --- |
| Token 无效 | `"40101"` | 无效凭证，请重新登录 |
| Token 已过期 | `"40101"` | 登录已过期，请重新登录 |
| Token 已登出 | `"40101"` | 登录已过期，请重新登录 |
| 当前密码错误 | `"40101"` | 当前密码错误 |
| 账号被禁用 | `"40301"` | 账号已被禁用 |
| 参数校验失败 | `"40001"` | 参数校验失败 |
| 新账户名已被占用 | `"40901"` | 新账户名已被占用 |
| 服务异常 | `"50001"` | 服务内部错误 |

---

### 3.6 用户注册

```text
POST /deep/research/auth/register
```

该接口用于创建新用户账号，属于公开接口，不需要携带 JWT

约束：

- 注册成功后不返回 Token
- 用户需要使用新账户名和密码调用 3.1 用户登录接口获取 Token
- 账户名全局唯一
- 密码必须由前端完成二次确认，接口不接收确认密码字段
- 新用户默认角色为 `USER`
- 新用户默认状态为 `ACTIVE`
- 显示名称为空时使用账户名作为默认值
- 邮箱为空时保存为 `null`

#### 请求示例

```json
{
  "body": {
    "username": "new_user",
    "password": "password-123",
    "displayName": "New User",
    "email": "new_user@example.com"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `body.username` | 登录账户名 | string | 是 | `"new_user"` |
| `body.password` | 登录密码 | string | 是 | `"password-123"` |
| `body.displayName` | 用户显示名称 | string | 否 | `"New User"` |
| `body.email` | 用户邮箱 | string | 否 | `"new_user@example.com"` |

字段校验规则：

| 字段 | 规则 |
| --- | --- |
| `username` | 长度 3 到 64，允许字母、数字、下划线、点、连字符，全局唯一 |
| `password` | 长度 8 到 64，必须包含字母和数字 |
| `displayName` | 长度不超过 128，为空时使用 `username` |
| `email` | 邮箱格式，长度不超过 128，可为空 |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1002",
    "username": "new_user",
    "displayName": "New User",
    "email": "new_user@example.com",
    "role": "USER",
    "status": "ACTIVE"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 用户 ID | string | `1002` |
| `data.username` | 登录账户名 | string | `"new_user"` |
| `data.displayName` | 显示名称 | string | `"New User"` |
| `data.email` | 邮箱 | string | `"new_user@example.com"` |
| `data.role` | 用户角色 | string | `"USER"` |
| `data.status` | 用户状态 | string | `"ACTIVE"` |

#### 失败响应示例

```json
{
  "code": "40901",
  "message": "账户名已存在",
  "data": null
}
```

#### 失败响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `code` | 业务错误码 | string | `"40901"` |
| `message` | 错误说明 | string | `"账户名已存在"` |
| `data` | 失败时固定为 `null` | null | `null` |

#### 失败场景

| 场景 | code | message |
| --- | --- | --- |
| 参数校验失败 | `"40001"` | 参数校验失败 |
| 账户名已存在 | `"40901"` | 账户名已存在 |
| 服务异常 | `"50001"` | 服务内部错误 |

---

## 4. 调研专题

### 4.1 创建专题

```text
POST /deep/research/topics
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "body": {
    "name": "多 Agent 调研框架综述",
    "topic": "对比主流多 Agent 调研框架的架构与适用性",
    "timeRange": {
      "from": "2022-01-01",
      "to": "2026-12-05"
    },
    "preferredSources": ["CNKI", "OPENALEX", "WEB_SEARCH", "LOCAL_PDF"],
    "excludeKeywords": ["论文代写", "商业推广"]
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `body.name` | 专题名称 | string | 是 | `"多 Agent 调研框架综述"` |
| `body.topic` | 调研主题描述 | string | 是 | `"对比主流多 Agent..."` |
| `body.timeRange.from` | 时间范围开始日期 | string | 否 | `"2022-01-01"` |
| `body.timeRange.to` | 时间范围结束日期 | string | 否 | `"2026-12-05"` |
| `body.preferredSources` | 偏好来源列表 | array[string] | 否 | `["CNKI"]` |
| `body.excludeKeywords` | 排除关键词列表 | array[string] | 否 | `["商业推广"]` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "name": "多 Agent 调研框架综述",
    "topic": "对比主流多 Agent 调研框架的架构与适用性",
    "timeRange": {
      "from": "2022-01-01",
      "to": "2026-12-05"
    },
    "preferredSources": ["CNKI", "OPENALEX", "WEB_SEARCH", "LOCAL_PDF"],
    "excludeKeywords": ["论文代写", "商业推广"],
    "ownerId": "1001",
    "status": "NORMAL",
    "createdAt": "2026-12-08 10:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 10:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 专题 ID | string | `1001` |
| `data.name` | 专题名称 | string | `"多 Agent 调研框架综述"` |
| `data.topic` | 调研主题描述 | string | `"对比主流多 Agent..."` |
| `data.timeRange.from` | 时间范围开始日期 | string | `"2022-01-01"` |
| `data.timeRange.to` | 时间范围结束日期 | string | `"2026-12-05"` |
| `data.preferredSources` | 偏好来源列表 | array[string] | `["CNKI"]` |
| `data.excludeKeywords` | 排除关键词列表 | array[string] | `["商业推广"]` |
| `data.ownerId` | 专题所有者用户 ID | string | `1001` |
| `data.status` | 专题状态 | string | `"NORMAL"` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |
| `data.updatedAt` | 更新时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40001",
  "message": "专题名称不能为空",
  "data": null
}
```

---

### 4.2 分页查询我的专题

```text
GET /deep/research/topics
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "query": {
    "page": 1,
    "size": 10,
    "sort": "createdAt,desc",
    "name": "Agent",
    "status": "NORMAL"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `query.page` | 页码，从 1 开始 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.sort` | 排序表达式 | string | 否 | `"createdAt,desc"` |
| `query.name` | 专题名称模糊查询 | string | 否 | `"Agent"` |
| `query.status` | 专题状态筛选 | string | 否 | `"NORMAL"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "1001",
        "name": "多 Agent 调研框架综述",
        "topic": "对比主流多 Agent 调研框架的架构与适用性",
        "timeRange": {
          "from": "2022-01-01",
          "to": "2026-12-05"
        },
        "preferredSources": ["CNKI", "OPENALEX"],
        "excludeKeywords": ["商业推广"],
        "ownerId": "1001",
        "status": "NORMAL",
        "createdAt": "2026-12-08 10:00:00.000000 +00:00",
        "updatedAt": "2026-12-08 10:00:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.page` | 当前页码 | number | `1` |
| `data.size` | 每页条数 | number | `10` |
| `data.total` | 总记录数 | number | `1` |
| `data.pages` | 总页数 | number | `1` |
| `data.items[].id` | 专题 ID | string | `1001` |
| `data.items[].name` | 专题名称 | string | `"多 Agent 调研框架综述"` |
| `data.items[].topic` | 调研主题描述 | string | `"对比主流多 Agent..."` |
| `data.items[].timeRange.from` | 开始日期 | string | `"2022-01-01"` |
| `data.items[].timeRange.to` | 结束日期 | string | `"2026-12-05"` |
| `data.items[].preferredSources` | 偏好来源列表 | array[string] | `["CNKI"]` |
| `data.items[].excludeKeywords` | 排除关键词列表 | array[string] | `["商业推广"]` |
| `data.items[].ownerId` | 所有者用户 ID | string | `1001` |
| `data.items[].status` | 专题状态 | string | `"NORMAL"` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |
| `data.items[].updatedAt` | 更新时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "Token 无效或已过期",
  "data": null
}
```

---

### 4.3 查询专题详情

```text
GET /deep/research/topics/{topicId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "topicId": "1001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.topicId` | 专题 ID | string | 是 | `1001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "name": "多 Agent 调研框架综述",
    "topic": "对比主流多 Agent 调研框架的架构与适用性",
    "timeRange": {
      "from": "2022-01-01",
      "to": "2026-12-05"
    },
    "preferredSources": ["CNKI", "OPENALEX"],
    "excludeKeywords": ["商业推广"],
    "ownerId": "1001",
    "status": "NORMAL",
    "createdAt": "2026-12-08 10:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 10:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 专题 ID | string | `1001` |
| `data.name` | 专题名称 | string | `"多 Agent 调研框架综述"` |
| `data.topic` | 调研主题描述 | string | `"对比主流多 Agent..."` |
| `data.timeRange.from` | 开始日期 | string | `"2022-01-01"` |
| `data.timeRange.to` | 结束日期 | string | `"2026-12-05"` |
| `data.preferredSources` | 偏好来源列表 | array[string] | `["CNKI"]` |
| `data.excludeKeywords` | 排除关键词列表 | array[string] | `["商业推广"]` |
| `data.ownerId` | 所有者用户 ID | string | `1001` |
| `data.status` | 专题状态 | string | `"NORMAL"` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |
| `data.updatedAt` | 更新时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "专题不存在",
  "data": null
}
```

---

### 4.4 更新专题

```text
PUT /deep/research/topics/{topicId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "topicId": "1001"
  },
  "body": {
    "name": "多 Agent 调研框架综述（更新）",
    "topic": "对比主流多 Agent 调研框架的研究现状与局限",
    "timeRange": {
      "from": "2022-01-01",
      "to": "2026-12-08"
    },
    "preferredSources": ["CNKI", "OPENALEX", "SEMANTIC_SCHOLAR"],
    "excludeKeywords": ["论文代写"]
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.topicId` | 专题 ID | string | 是 | `1001` |
| `body.name` | 专题名称 | string | 是 | `"多 Agent 调研框架综述（更新）"` |
| `body.topic` | 调研主题描述 | string | 是 | `"对比主流多 Agent..."` |
| `body.timeRange.from` | 开始日期 | string | 否 | `"2022-01-01"` |
| `body.timeRange.to` | 结束日期 | string | 否 | `"2026-12-08"` |
| `body.preferredSources` | 偏好来源列表 | array[string] | 否 | `["CNKI"]` |
| `body.excludeKeywords` | 排除关键词列表 | array[string] | 否 | `["论文代写"]` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "name": "多 Agent 调研框架综述（更新）",
    "topic": "对比主流多 Agent 调研框架的研究现状与局限",
    "timeRange": {
      "from": "2022-01-01",
      "to": "2026-12-08"
    },
    "preferredSources": ["CNKI", "OPENALEX", "SEMANTIC_SCHOLAR"],
    "excludeKeywords": ["论文代写"],
    "ownerId": "1001",
    "status": "NORMAL",
    "createdAt": "2026-12-08 10:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 11:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `5.3 查询专题详情`，此处 `data.updatedAt` 为本次更新时间。

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "无权访问该专题",
  "data": null
}
```

---

### 4.5 删除专题

```text
DELETE /deep/research/topics/{topicId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "topicId": "1001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.topicId` | 专题 ID | string | 是 | `1001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "1001",
    "deleted": true
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 已删除专题 ID | string | `1001` |
| `data.deleted` | 是否删除成功 | boolean | `true` |

#### 失败响应示例

```json
{
  "code": "40901",
  "message": "专题存在运行中任务，无法删除",
  "data": null
}
```

---

### 4.6 将已有资料追加到专题

```text
POST /deep/research/topics/{topicId}/materials/attach
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "topicId": "1001"
  },
  "body": {
    "materialIds": [2001, 2002]
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.topicId` | 专题 ID | string | 是 | `1001` |
| `body.materialIds` | 待追加资料 ID 列表 | array[number] | 是 | `[2001, 2002]` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "topicId": "1001",
    "attachedMaterialIds": [2001, 2002],
    "skippedMaterialIds": [],
    "attachedCount": 2
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.topicId` | 专题 ID | string | `1001` |
| `data.attachedMaterialIds` | 成功追加的资料 ID 列表 | array[number] | `[2001]` |
| `data.skippedMaterialIds` | 跳过的资料 ID 列表 | array[number] | `[]` |
| `data.attachedCount` | 成功追加数量 | number | `2` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "部分资料不存在",
  "data": null
}
```

---

## 5. 调研任务

### 5.1 发起调研任务

```text
POST /deep/research/tasks
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9...",
    "Idempotency-Key": "task-20261208-001"
  },
  "body": {
    "topicId": "1001",
    "maxRetrievalRounds": 2,
    "enableWebSearch": true,
    "enablePaidSources": true,
    "mcpTools": ["PDF_PARSER", "WEB_SEARCH"]
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `headers.Idempotency-Key` | 幂等键 | string | 否 | `"task-20261208-001"` |
| `body.topicId` | 专题 ID | string | 是 | `1001` |
| `body.maxRetrievalRounds` | 最大补检轮次 | number | 否 | `2` |
| `body.enableWebSearch` | 是否启用网页搜索 | boolean | 否 | `true` |
| `body.enablePaidSources` | 是否启用用户 Key 付费源 | boolean | 否 | `true` |
| `body.mcpTools` | MCP 工具列表 | array[string] | 否 | `["PDF_PARSER"]` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "3001",
    "topicId": "1001",
    "status": "CREATED",
    "currentNode": "PLANNING",
    "retrievalRound": 0,
    "maxRetrievalRounds": 2,
    "retryCount": 0,
    "maxRetryCount": 3,
    "errorMessage": null,
    "startedAt": null,
    "finishedAt": null,
    "createdAt": "2026-12-08 12:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 12:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 任务 ID | string | `3001` |
| `data.topicId` | 专题 ID | string | `1001` |
| `data.status` | 任务状态 | string | `"CREATED"` |
| `data.currentNode` | 当前节点 | string | `"PLANNING"` |
| `data.retrievalRound` | 当前检索轮次 | number | `0` |
| `data.maxRetrievalRounds` | 最大检索轮次 | number | `2` |
| `data.retryCount` | 已重试次数 | number | `0` |
| `data.maxRetryCount` | 最大重试次数 | number | `3` |
| `data.errorMessage` | 错误信息 | string / null | `null` |
| `data.startedAt` | 开始时间 | string / null | `null` |
| `data.finishedAt` | 结束时间 | string / null | `null` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 12:00:00.000000 +00:00"` |
| `data.updatedAt` | 更新时间 | string | `"2026-12-08 12:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "专题不存在",
  "data": null
}
```

---

### 5.2 查询任务状态

```text
GET /deep/research/tasks/{taskId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "3001",
    "topicId": "1001",
    "status": "RETRIEVING",
    "currentNode": "RETRIEVAL",
    "retrievalRound": 1,
    "maxRetrievalRounds": 2,
    "retryCount": 0,
    "maxRetryCount": 3,
    "errorMessage": null,
    "startedAt": "2026-12-08 12:01:00.000000 +00:00",
    "finishedAt": null,
    "createdAt": "2026-12-08 12:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 12:05:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `6.1 发起调研任务`。

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "任务不存在",
  "data": null
}
```

---

### 5.3 分页查询任务

```text
GET /deep/research/tasks
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "query": {
    "page": 1,
    "size": 10,
    "sort": "createdAt,desc",
    "topicId": "1001",
    "status": "COMPLETED"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.sort` | 排序表达式 | string | 否 | `"createdAt,desc"` |
| `query.topicId` | 专题 ID 筛选 | string | 否 | `1001` |
| `query.status` | 任务状态筛选 | string | 否 | `"COMPLETED"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "3001",
        "topicId": "1001",
        "status": "COMPLETED",
        "currentNode": "COMPLETED",
        "retrievalRound": 1,
        "maxRetrievalRounds": 2,
        "retryCount": 0,
        "maxRetryCount": 3,
        "errorMessage": null,
        "startedAt": "2026-12-08 12:01:00.000000 +00:00",
        "finishedAt": "2026-12-08 12:20:00.000000 +00:00",
        "createdAt": "2026-12-08 12:00:00.000000 +00:00",
        "updatedAt": "2026-12-08 12:20:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.page` | 当前页码 | number | `1` |
| `data.size` | 每页条数 | number | `10` |
| `data.total` | 总记录数 | number | `1` |
| `data.pages` | 总页数 | number | `1` |
| `data.items[].id` | 任务 ID | string | `3001` |
| `data.items[].topicId` | 专题 ID | string | `1001` |
| `data.items[].status` | 任务状态 | string | `"COMPLETED"` |
| `data.items[].currentNode` | 当前节点 | string | `"COMPLETED"` |
| `data.items[].retrievalRound` | 当前检索轮次 | number | `1` |
| `data.items[].maxRetrievalRounds` | 最大检索轮次 | number | `2` |
| `data.items[].retryCount` | 已重试次数 | number | `0` |
| `data.items[].maxRetryCount` | 最大重试次数 | number | `3` |
| `data.items[].errorMessage` | 错误信息 | string / null | `null` |
| `data.items[].startedAt` | 开始时间 | string / null | `"2026-12-08 12:01:00.000000 +00:00"` |
| `data.items[].finishedAt` | 结束时间 | string / null | `"2026-12-08 12:20:00.000000 +00:00"` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 12:00:00.000000 +00:00"` |
| `data.items[].updatedAt` | 更新时间 | string | `"2026-12-08 12:20:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "Token 无效或已过期",
  "data": null
}
```

---

### 5.4 取消任务

```text
POST /deep/research/tasks/{taskId}/cancel
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  },
  "body": {}
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "3001",
    "topicId": "1001",
    "status": "CANCELLED",
    "currentNode": "RETRIEVING",
    "retrievalRound": 1,
    "maxRetrievalRounds": 2,
    "retryCount": 0,
    "maxRetryCount": 3,
    "errorMessage": null,
    "startedAt": "2026-12-08 12:01:00.000000 +00:00",
    "finishedAt": "2026-12-08 12:10:00.000000 +00:00",
    "createdAt": "2026-12-08 12:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 12:10:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `6.1 发起调研任务`。

#### 失败响应示例

```json
{
  "code": "40901",
  "message": "任务已完成，无法取消",
  "data": null
}
```

---

### 5.5 失败后重试

```text
POST /deep/research/tasks/{taskId}/retry
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  },
  "body": {}
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "3001",
    "topicId": "1001",
    "status": "RETRYING",
    "currentNode": "EVALUATING",
    "retrievalRound": 1,
    "maxRetrievalRounds": 2,
    "retryCount": 1,
    "maxRetryCount": 3,
    "errorMessage": null,
    "startedAt": "2026-12-08 12:01:00.000000 +00:00",
    "finishedAt": null,
    "createdAt": "2026-12-08 12:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 12:12:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `6.1 发起调研任务`。

#### 失败响应示例

```json
{
  "code": "40901",
  "message": "仅失败任务可以重试",
  "data": null
}
```

---

### 5.6 查询 Agent 节点记录

```text
GET /deep/research/tasks/{taskId}/nodes
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  },
  "query": {
    "page": 1,
    "size": 10,
    "agentType": "RETRIEVAL"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.agentType` | Agent 类型筛选 | string | 否 | `"RETRIEVAL"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "4001",
        "taskId": "3001",
        "agentType": "RETRIEVAL",
        "nodeName": "retrieval-node",
        "status": "SUCCESS",
        "inputSummary": "检索关键词：多 Agent 调研框架",
        "outputSummary": "命中资料 28 条",
        "retryCount": 0,
        "durationMs": 3500,
        "tokenUsage": {
          "inputTokens": 1200,
          "outputTokens": 300,
          "totalTokens": 1500,
          "model": "qwen-plus"
        },
        "errorMessage": null,
        "createdAt": "2026-12-08 12:02:00.000000 +00:00",
        "finishedAt": "2026-12-08 12:02:03.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 节点记录 ID | string | `4001` |
| `data.items[].taskId` | 任务 ID | string | `3001` |
| `data.items[].agentType` | Agent 类型 | string | `"RETRIEVAL"` |
| `data.items[].nodeName` | Graph 节点名称 | string | `"retrieval-node"` |
| `data.items[].status` | 节点状态 | string | `"SUCCESS"` |
| `data.items[].inputSummary` | 输入摘要 | string | `"检索关键词..."` |
| `data.items[].outputSummary` | 输出摘要 | string | `"命中资料 28 条"` |
| `data.items[].retryCount` | 重试次数 | number | `0` |
| `data.items[].durationMs` | 耗时，毫秒 | number | `3500` |
| `data.items[].tokenUsage.inputTokens` | 输入 Token 数 | number | `1200` |
| `data.items[].tokenUsage.outputTokens` | 输出 Token 数 | number | `300` |
| `data.items[].tokenUsage.totalTokens` | 总 Token 数 | number | `1500` |
| `data.items[].tokenUsage.model` | 模型名称 | string | `"qwen-plus"` |
| `data.items[].errorMessage` | 错误信息 | string / null | `null` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 12:02:00.000000 +00:00"` |
| `data.items[].finishedAt` | 结束时间 | string / null | `"2026-12-08 12:02:03.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "任务不存在",
  "data": null
}
```

---

### 5.7 查询任务事件

```text
GET /deep/research/tasks/{taskId}/events
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  },
  "query": {
    "page": 1,
    "size": 10,
    "eventType": "TASK_STATUS_CHANGED"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.eventType` | 事件类型筛选 | string | 否 | `"TASK_STATUS_CHANGED"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "5001",
        "taskId": "3001",
        "eventType": "TASK_STATUS_CHANGED",
        "eventStatus": "PROCESSED",
        "messageId": "msg-001",
        "payload": {
          "from": "CREATED",
          "to": "PLANNING"
        },
        "errorMessage": null,
        "occurredAt": "2026-12-08 12:01:00.000000 +00:00",
        "createdAt": "2026-12-08 12:01:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 事件 ID | string | `5001` |
| `data.items[].taskId` | 任务 ID | string | `3001` |
| `data.items[].eventType` | 事件类型 | string | `"TASK_STATUS_CHANGED"` |
| `data.items[].eventStatus` | 事件处理状态 | string | `"PROCESSED"` |
| `data.items[].messageId` | RabbitMQ 消息 ID | string | `"msg-001"` |
| `data.items[].payload` | 脱敏事件载荷 | object | `{"from":"CREATED"}` |
| `data.items[].errorMessage` | 错误信息 | string / null | `null` |
| `data.items[].occurredAt` | 事件发生时间 | string | `"2026-12-08 12:01:00.000000 +00:00"` |
| `data.items[].createdAt` | 记录创建时间 | string | `"2026-12-08 12:01:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "任务不存在",
  "data": null
}
```

---

### 5.8 查询任务进度

```text
GET /deep/research/tasks/{taskId}/progress
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "taskId": "3001",
    "status": "EVALUATING",
    "currentNode": "EVALUATION",
    "percent": 45,
    "message": "正在评估资料质量",
    "retrievalRound": 1,
    "maxRetrievalRounds": 2,
    "updatedAt": "2026-12-08 12:08:00.000000 +00:00",
    "nodes": [
      {
        "nodeName": "planning-node",
        "agentType": "PLANNING",
        "status": "SUCCESS",
        "durationMs": 1800
      },
      {
        "nodeName": "retrieval-node",
        "agentType": "RETRIEVAL",
        "status": "SUCCESS",
        "durationMs": 3500
      },
      {
        "nodeName": "evaluation-node",
        "agentType": "EVALUATION",
        "status": "RUNNING",
        "durationMs": null
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.taskId` | 任务 ID | string | `3001` |
| `data.status` | 任务状态 | string | `"EVALUATING"` |
| `data.currentNode` | 当前节点 | string | `"EVALUATION"` |
| `data.percent` | 粗略进度百分比 | number | `45` |
| `data.message` | 当前进度说明 | string | `"正在评估资料质量"` |
| `data.retrievalRound` | 当前检索轮次 | number | `1` |
| `data.maxRetrievalRounds` | 最大检索轮次 | number | `2` |
| `data.updatedAt` | 进度更新时间 | string | `"2026-12-08 12:08:00.000000 +00:00"` |
| `data.nodes[].nodeName` | 节点名称 | string | `"planning-node"` |
| `data.nodes[].agentType` | Agent 类型 | string | `"PLANNING"` |
| `data.nodes[].status` | 节点状态 | string | `"SUCCESS"` |
| `data.nodes[].durationMs` | 节点耗时 | number / null | `1800` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "任务不存在",
  "data": null
}
```

---

## 6. 资料与知识库

### 6.1 上传 PDF

```text
POST /deep/research/topics/{topicId}/materials/upload
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "topicId": "1001"
  },
  "formData": {
    "file": "@/tmp/research.pdf"
  }
}
```

> 实际 `Content-Type` 为 `multipart/form-data`，字段名为 `file`。

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.topicId` | 专题 ID | string | 是 | `1001` |
| `formData.file` | PDF 文件 | file | 是 | `"@/tmp/research.pdf"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "2001",
    "topicId": "1001",
    "taskId": null,
    "title": "research.pdf",
    "url": null,
    "doi": null,
    "externalId": "local/2026/12/research.pdf",
    "sourceType": "PDF",
    "provider": "LOCAL_PDF",
    "publishedAt": null,
    "authors": [],
    "abstractText": null,
    "qualityScore": null,
    "relevanceScore": null,
    "status": "ACTIVE",
    "rawMetadata": {
      "fileName": "research.pdf",
      "fileSize": 204800,
      "pageCount": 12,
      "objectKey": "local/2026/12/research.pdf"
    },
    "createdAt": "2026-12-08 13:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 13:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 资料 ID | string | `2001` |
| `data.topicId` | 专题 ID | string | `1001` |
| `data.taskId` | 采集任务 ID | number / null | `null` |
| `data.title` | 资料标题 | string | `"research.pdf"` |
| `data.url` | 原始链接 | string / null | `null` |
| `data.doi` | DOI | string / null | `null` |
| `data.externalId` | 外部 ID 或对象键 | string | `"local/..."` |
| `data.sourceType` | 资料类型 | string | `"PDF"` |
| `data.provider` | 提供方 | string | `"LOCAL_PDF"` |
| `data.publishedAt` | 发布时间 | string / null | `null` |
| `data.authors` | 作者列表 | array[string] | `[]` |
| `data.abstractText` | 摘要 | string / null | `null` |
| `data.qualityScore` | 质量评分 | number / null | `null` |
| `data.relevanceScore` | 相关性评分 | number / null | `null` |
| `data.status` | 资料状态 | string | `"ACTIVE"` |
| `data.rawMetadata.fileName` | 原始文件名 | string | `"research.pdf"` |
| `data.rawMetadata.fileSize` | 文件大小，字节 | number | `204800` |
| `data.rawMetadata.pageCount` | PDF 页数 | number | `12` |
| `data.rawMetadata.objectKey` | MinIO 对象键 | string | `"local/..."` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 13:00:00.000000 +00:00"` |
| `data.updatedAt` | 更新时间 | string | `"2026-12-08 13:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40001",
  "message": "仅支持 PDF 文件",
  "data": null
}
```

---

### 6.2 查询专题资料

```text
GET /deep/research/topics/{topicId}/materials
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "topicId": "1001"
  },
  "query": {
    "page": 1,
    "size": 10,
    "sourceType": "PDF",
    "status": "ACTIVE"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.topicId` | 专题 ID | string | 是 | `1001` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.sourceType` | 资料类型筛选 | string | 否 | `"PDF"` |
| `query.status` | 资料状态筛选 | string | 否 | `"ACTIVE"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "2001",
        "topicId": "1001",
        "taskId": null,
        "title": "research.pdf",
        "url": null,
        "doi": null,
        "externalId": "local/2026/12/research.pdf",
        "sourceType": "PDF",
        "provider": "LOCAL_PDF",
        "publishedAt": null,
        "authors": [],
        "abstractText": null,
        "qualityScore": null,
        "relevanceScore": null,
        "status": "ACTIVE",
        "rawMetadata": {
          "fileName": "research.pdf",
          "fileSize": 204800,
          "pageCount": 12,
          "objectKey": "local/2026/12/research.pdf"
        },
        "createdAt": "2026-12-08 13:00:00.000000 +00:00",
        "updatedAt": "2026-12-08 13:00:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

字段同 `7.1 上传 PDF`，外层分页字段见 `3.3 PageVo<T>`。

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "专题不存在",
  "data": null
}
```

---

### 6.3 查询资料详情

```text
GET /deep/research/materials/{materialId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "materialId": "2001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.materialId` | 资料 ID | string | 是 | `2001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "2001",
    "topicId": "1001",
    "taskId": null,
    "title": "research.pdf",
    "url": null,
    "doi": null,
    "externalId": "local/2026/12/research.pdf",
    "sourceType": "PDF",
    "provider": "LOCAL_PDF",
    "publishedAt": null,
    "authors": [],
    "abstractText": null,
    "qualityScore": null,
    "relevanceScore": null,
    "status": "ACTIVE",
    "rawMetadata": {
      "fileName": "research.pdf",
      "fileSize": 204800,
      "pageCount": 12,
      "objectKey": "local/2026/12/research.pdf"
    },
    "createdAt": "2026-12-08 13:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 13:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `7.1 上传 PDF`。

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "资料不存在",
  "data": null
}
```

---

### 6.4 删除资料

```text
DELETE /deep/research/materials/{materialId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "materialId": "2001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.materialId` | 资料 ID | string | 是 | `2001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "2001",
    "deleted": true
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 已删除资料 ID | string | `2001` |
| `data.deleted` | 是否删除成功 | boolean | `true` |

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "无权删除该资料",
  "data": null
}
```

---

### 6.5 查询文档分片

```text
GET /deep/research/materials/{materialId}/chunks
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "materialId": "2001"
  },
  "query": {
    "page": 1,
    "size": 10
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.materialId` | 资料 ID | string | 是 | `2001` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "6001",
        "materialId": "2001",
        "chunkIndex": 0,
        "sectionTitle": "1. 引言",
        "content": "多 Agent 调研框架通过多个智能体协同完成资料检索……",
        "embeddingDimension": 1024,
        "pageNo": 1,
        "urlAnchor": null,
        "tokenCount": 320,
        "metadata": {
          "chunkStrategy": "SEMANTIC",
          "language": "zh"
        },
        "createdAt": "2026-12-08 13:05:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 分片 ID | string | `6001` |
| `data.items[].materialId` | 资料 ID | string | `2001` |
| `data.items[].chunkIndex` | 分片序号 | number | `0` |
| `data.items[].sectionTitle` | 章节标题 | string | `"1. 引言"` |
| `data.items[].content` | 分片正文 | string | `"多 Agent 调研框架..."` |
| `data.items[].embeddingDimension` | 向量维度 | number | `1024` |
| `data.items[].pageNo` | PDF 页码 | number / null | `1` |
| `data.items[].urlAnchor` | 网页锚点 | string / null | `null` |
| `data.items[].tokenCount` | Token 数 | number | `320` |
| `data.items[].metadata.chunkStrategy` | 分块策略 | string | `"SEMANTIC"` |
| `data.items[].metadata.language` | 文本语言 | string | `"zh"` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 13:05:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "资料不存在",
  "data": null
}
```

---

### 6.6 重新分块与向量化

```text
POST /deep/research/materials/{materialId}/reindex
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "materialId": "2001"
  },
  "body": {
    "force": false
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.materialId` | 资料 ID | string | 是 | `2001` |
| `body.force` | 是否强制重建已有分片 | boolean | 否 | `false` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "materialId": "2001",
    "chunkCount": 24,
    "status": "SUCCESS",
    "message": "重新分块与向量化完成"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.materialId` | 资料 ID | string | `2001` |
| `data.chunkCount` | 重建后的分片数量 | number | `24` |
| `data.status` | 重建状态 | string | `"SUCCESS"` |
| `data.message` | 结果说明 | string | `"重新分块与向量化完成"` |

#### 失败响应示例

```json
{
  "code": "50003",
  "message": "PDF 解析失败",
  "data": null
}
```

---

## 7. 调研计划与报告

### 7.1 查询调研计划

```text
GET /deep/research/tasks/{taskId}/plan
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "7001",
    "taskId": "3001",
    "version": 1,
    "status": "ACTIVE",
    "planJson": {
      "goal": "梳理多 Agent 调研框架研究现状",
      "keywords": ["multi-agent", "deep research", "RAG"],
      "sources": ["OPENALEX", "CNKI", "WEB_SEARCH"],
      "subTasks": [
        {
          "step": 1,
          "agentType": "RETRIEVAL",
          "description": "检索多 Agent 调研框架相关资料"
        },
        {
          "step": 2,
          "agentType": "EVALUATION",
          "description": "对资料进行相关性评分和过滤"
        }
      ]
    },
    "createdAt": "2026-12-08 12:01:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 计划 ID | string | `7001` |
| `data.taskId` | 任务 ID | string | `3001` |
| `data.version` | 计划版本 | number | `1` |
| `data.status` | 计划状态 | string | `"ACTIVE"` |
| `data.planJson.goal` | 调研目标 | string | `"梳理多 Agent..."` |
| `data.planJson.keywords` | 检索关键词 | array[string] | `["multi-agent"]` |
| `data.planJson.sources` | 计划使用来源 | array[string] | `["OPENALEX"]` |
| `data.planJson.subTasks[].step` | 子任务序号 | number | `1` |
| `data.planJson.subTasks[].agentType` | Agent 类型 | string | `"RETRIEVAL"` |
| `data.planJson.subTasks[].description` | 子任务说明 | string | `"检索相关资料"` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 12:01:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "任务计划不存在",
  "data": null
}
```

---

### 7.2 查询任务报告

```text
GET /deep/research/tasks/{taskId}/report
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "taskId": "3001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.taskId` | 任务 ID | string | 是 | `3001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "5001",
    "taskId": "3001",
    "topicId": "1001",
    "title": "多 Agent 调研框架综述",
    "version": 1,
    "contentMd": "# 摘要\n...",
    "status": "COMPLETED",
    "evidenceCount": 38,
    "createdAt": "2026-12-08 12:18:00.000000 +00:00",
    "updatedAt": "2026-12-08 12:20:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 报告 ID | string | `5001` |
| `data.taskId` | 任务 ID | string | `3001` |
| `data.topicId` | 专题 ID | string | `1001` |
| `data.title` | 报告标题 | string | `"多 Agent 调研框架综述"` |
| `data.version` | 报告版本 | number | `1` |
| `data.contentMd` | Markdown 正文 | string | `"# 摘要\n..."` |
| `data.status` | 报告状态 | string | `"COMPLETED"` |
| `data.evidenceCount` | 证据数量 | number | `38` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 12:18:00.000000 +00:00"` |
| `data.updatedAt` | 更新时间 | string | `"2026-12-08 12:20:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "报告不存在",
  "data": null
}
```

---

### 7.3 查询报告详情

```text
GET /deep/research/reports/{reportId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "reportId": "5001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.reportId` | 报告 ID | string | 是 | `5001` |

#### 成功响应示例

字段同 `8.2 查询任务报告`。

#### 成功响应字段说明

字段同 `8.2 查询任务报告`。

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "无权访问该报告",
  "data": null
}
```

---

### 7.4 查询报告快照

```text
GET /deep/research/reports/{reportId}/versions
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "reportId": "5001"
  },
  "query": {
    "page": 1,
    "size": 10
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.reportId` | 报告 ID | string | 是 | `5001` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "8001",
        "reportId": "5001",
        "version": 1,
        "contentMd": "# 摘要\n...",
        "note": "首次生成报告",
        "createdAt": "2026-12-08 12:20:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 快照 ID | string | `8001` |
| `data.items[].reportId` | 报告 ID | string | `5001` |
| `data.items[].version` | 快照版本 | number | `1` |
| `data.items[].contentMd` | 快照 Markdown 正文 | string | `"# 摘要\n..."` |
| `data.items[].note` | 快照备注 | string / null | `"首次生成报告"` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 12:20:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "报告不存在",
  "data": null
}
```

---

### 7.5 查询证据引用

```text
GET /deep/research/reports/{reportId}/evidence
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "reportId": "5001"
  },
  "query": {
    "page": 1,
    "size": 10,
    "verificationStatus": "PASSED"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.reportId` | 报告 ID | string | 是 | `5001` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.verificationStatus` | 校验状态筛选 | string | 否 | `"PASSED"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "9001",
        "evidenceNo": "E-001",
        "taskId": "3001",
        "reportId": "5001",
        "materialId": "2001",
        "chunkId": "6001",
        "statement": "RAG 能显著降低长文档问答中的事实偏差。",
        "quote": "实验显示引用准确率提升……",
        "pageNo": 5,
        "urlAnchor": null,
        "score": 0.91,
        "usedByAgent": "WRITING",
        "verificationStatus": "PASSED",
        "metadata": {
          "citationFormat": "GB/T 7714"
        },
        "createdAt": "2026-12-08 12:19:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 证据 ID | string | `9001` |
| `data.items[].evidenceNo` | 证据编号 | string | `"E-001"` |
| `data.items[].taskId` | 任务 ID | string | `3001` |
| `data.items[].reportId` | 报告 ID | string | `5001` |
| `data.items[].materialId` | 来源资料 ID | string | `2001` |
| `data.items[].chunkId` | 来源分片 ID | string | `6001` |
| `data.items[].statement` | 报告中的表述 | string | `"RAG 能显著..."` |
| `data.items[].quote` | 原文摘录 | string | `"实验显示..."` |
| `data.items[].pageNo` | PDF 页码 | number / null | `5` |
| `data.items[].urlAnchor` | 网页锚点 | string / null | `null` |
| `data.items[].score` | 证据强度 | number | `0.91` |
| `data.items[].usedByAgent` | 使用证据的 Agent | string | `"WRITING"` |
| `data.items[].verificationStatus` | 校验状态 | string | `"PASSED"` |
| `data.items[].metadata.citationFormat` | 引用格式 | string | `"GB/T 7714"` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 12:19:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "报告不存在",
  "data": null
}
```

---

### 7.6 从报告创建导出任务

```text
GET /deep/research/reports/{reportId}/export
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9...",
    "Idempotency-Key": "export-20261208-001"
  },
  "path": {
    "reportId": "5001"
  },
  "query": {
    "format": "DOCX"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `headers.Idempotency-Key` | 幂等键 | string | 否 | `"export-20261208-001"` |
| `path.reportId` | 报告 ID | string | 是 | `5001` |
| `query.format` | 导出格式 | string | 否 | `"DOCX"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "10001",
    "reportId": "5001",
    "format": "DOCX",
    "status": "PENDING",
    "fileName": null,
    "fileUrl": null,
    "errorMessage": null,
    "requestedAt": "2026-12-08 14:00:00.000000 +00:00",
    "finishedAt": null,
    "createdAt": "2026-12-08 14:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 14:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `9.2 查询导出状态`。

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "报告不存在",
  "data": null
}
```

---

## 8. 导出任务

### 8.1 创建导出任务

```text
POST /deep/research/exports
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9...",
    "Idempotency-Key": "export-20261208-002"
  },
  "body": {
    "reportId": "5001",
    "format": "PDF"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `headers.Idempotency-Key` | 幂等键 | string | 否 | `"export-20261208-002"` |
| `body.reportId` | 报告 ID | string | 是 | `5001` |
| `body.format` | 导出格式 | string | 否 | `"PDF"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "10002",
    "reportId": "5001",
    "format": "PDF",
    "status": "PENDING",
    "fileName": null,
    "fileUrl": null,
    "errorMessage": null,
    "requestedAt": "2026-12-08 14:01:00.000000 +00:00",
    "finishedAt": null,
    "createdAt": "2026-12-08 14:01:00.000000 +00:00",
    "updatedAt": "2026-12-08 14:01:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `9.2 查询导出状态`。

#### 失败响应示例

```json
{
  "code": "40001",
  "message": "不支持的导出格式",
  "data": null
}
```

---

### 8.2 查询导出状态

```text
GET /deep/research/exports/{exportId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "exportId": "10002"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.exportId` | 导出任务 ID | string | 是 | `10002` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "10002",
    "reportId": "5001",
    "format": "PDF",
    "status": "SUCCESS",
    "fileName": "research-report-5001.pdf",
    "fileUrl": "minio://deep-research/exports/research-report-5001.pdf",
    "errorMessage": null,
    "requestedAt": "2026-12-08 14:01:00.000000 +00:00",
    "finishedAt": "2026-12-08 14:03:00.000000 +00:00",
    "createdAt": "2026-12-08 14:01:00.000000 +00:00",
    "updatedAt": "2026-12-08 14:03:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 导出任务 ID | string | `10002` |
| `data.reportId` | 报告 ID | string | `5001` |
| `data.format` | 导出格式 | string | `"PDF"` |
| `data.status` | 导出状态 | string | `"SUCCESS"` |
| `data.fileName` | 导出文件名 | string / null | `"research-report-5001.pdf"` |
| `data.fileUrl` | MinIO 文件地址 | string / null | `"minio://..."` |
| `data.errorMessage` | 导出失败原因 | string / null | `null` |
| `data.requestedAt` | 请求时间 | string | `"2026-12-08 14:01:00.000000 +00:00"` |
| `data.finishedAt` | 完成时间 | string / null | `"2026-12-08 14:03:00.000000 +00:00"` |
| `data.createdAt` | 创建时间 | string | `"2026-12-08 14:01:00.000000 +00:00"` |
| `data.updatedAt` | 更新时间 | string | `"2026-12-08 14:03:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "导出任务不存在",
  "data": null
}
```

---

### 8.3 获取下载链接

```text
GET /deep/research/exports/{exportId}/download
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "exportId": "10002"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.exportId` | 导出任务 ID | string | 是 | `10002` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "exportId": "10002",
    "fileName": "research-report-5001.pdf",
    "format": "PDF",
    "downloadUrl": "https://minio.example.com/deep-research/exports/research-report-5001.pdf?X-Amz-Expires=300",
    "expiresAt": "2026-12-08 14:08:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.exportId` | 导出任务 ID | string | `10002` |
| `data.fileName` | 文件名 | string | `"research-report-5001.pdf"` |
| `data.format` | 导出格式 | string | `"PDF"` |
| `data.downloadUrl` | MinIO 预签名下载链接 | string | `"https://minio..."` |
| `data.expiresAt` | 下载链接过期时间 | string | `"2026-12-08 14:08:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "50005",
  "message": "导出文件尚未生成",
  "data": null
}
```

---

## 9. 用户凭据管理

### 9.1 查询我的凭据列表

```text
GET /deep/research/credentials
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "query": {
    "page": 1,
    "size": 10,
    "status": "ACTIVE"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `10` |
| `query.status` | 凭据状态筛选 | string | 否 | `"ACTIVE"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 10,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "11001",
        "userId": "1001",
        "provider": "CNKI",
        "secretTail": "****abcd",
        "status": "ACTIVE",
        "expiresAt": null,
        "createdAt": "2026-12-07 10:00:00.000000 +00:00",
        "updatedAt": "2026-12-08 10:00:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 凭据 ID | string | `11001` |
| `data.items[].userId` | 用户 ID | string | `1001` |
| `data.items[].provider` | 提供方 | string | `"CNKI"` |
| `data.items[].secretTail` | 脱敏尾号 | string | `"****abcd"` |
| `data.items[].status` | 凭据状态 | string | `"ACTIVE"` |
| `data.items[].expiresAt` | 过期时间 | string / null | `null` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-07 10:00:00.000000 +00:00"` |
| `data.items[].updatedAt` | 更新时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40101",
  "message": "Token 无效或已过期",
  "data": null
}
```

---

### 9.2 新增凭据

```text
POST /deep/research/credentials
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "body": {
    "provider": "CNKI",
    "apiKey": "user-provided-secret"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `body.provider` | 提供方标识 | string | 是 | `"CNKI"` |
| `body.apiKey` | API Key 明文 | string | 是 | `"user-provided-secret"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "11001",
    "userId": "1001",
    "provider": "CNKI",
    "secretTail": "****abcd",
    "status": "ACTIVE",
    "expiresAt": null,
    "createdAt": "2026-12-08 10:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 10:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `10.1 查询我的凭据列表` 的单条记录。

#### 失败响应示例

```json
{
  "code": "50004",
  "message": "用户凭据无效",
  "data": null
}
```

---

### 9.3 更新凭据

```text
PUT /deep/research/credentials/{credentialId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "credentialId": "11001"
  },
  "body": {
    "apiKey": "new-user-provided-secret",
    "status": "ACTIVE"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.credentialId` | 凭据 ID | string | 是 | `11001` |
| `body.apiKey` | 新的 API Key 明文 | string | 是 | `"new-user-provided-secret"` |
| `body.status` | 凭据状态 | string | 否 | `"ACTIVE"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "11001",
    "userId": "1001",
    "provider": "CNKI",
    "secretTail": "****efgh",
    "status": "ACTIVE",
    "expiresAt": null,
    "createdAt": "2026-12-08 10:00:00.000000 +00:00",
    "updatedAt": "2026-12-08 11:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

字段同 `10.1 查询我的凭据列表` 的单条记录。

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "无权修改该凭据",
  "data": null
}
```

---

### 9.4 删除凭据

```text
DELETE /deep/research/credentials/{credentialId}
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "credentialId": "11001"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.credentialId` | 凭据 ID | string | 是 | `11001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "id": "11001",
    "deleted": true
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.id` | 已删除凭据 ID | string | `11001` |
| `data.deleted` | 是否删除成功 | boolean | `true` |

#### 失败响应示例

```json
{
  "code": "40401",
  "message": "凭据不存在",
  "data": null
}
```

---

### 9.5 校验凭据有效性

```text
POST /deep/research/credentials/{credentialId}/validate
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "path": {
    "credentialId": "11001"
  },
  "body": {}
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `path.credentialId` | 凭据 ID | string | 是 | `11001` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "credentialId": "11001",
    "provider": "CNKI",
    "valid": true,
    "message": "凭据有效",
    "checkedAt": "2026-12-08 15:00:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.credentialId` | 凭据 ID | string | `11001` |
| `data.provider` | 提供方 | string | `"CNKI"` |
| `data.valid` | 是否有效 | boolean | `true` |
| `data.message` | 校验说明 | string | `"凭据有效"` |
| `data.checkedAt` | 校验时间 | string | `"2026-12-08 15:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "50004",
  "message": "凭据无效或已过期",
  "data": null
}
```

---

## 10. 工具与管理接口

### 10.1 工具服务健康检查

```text
GET /deep/research/tools/health
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "status": "UP",
    "components": [
      {
        "name": "PDF_PARSER",
        "status": "UP",
        "detail": "Apache PDFBox 可用"
      },
      {
        "name": "PGVECTOR_SEARCH",
        "status": "UP",
        "detail": "HNSW 索引可用"
      }
    ],
    "checkedAt": "2026-12-08 15:05:00.000000 +00:00"
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.status` | 工具服务整体状态 | string | `"UP"` |
| `data.components[].name` | 组件名称 | string | `"PDF_PARSER"` |
| `data.components[].status` | 组件状态 | string | `"UP"` |
| `data.components[].detail` | 组件说明 | string | `"Apache PDFBox 可用"` |
| `data.checkedAt` | 检查时间 | string | `"2026-12-08 15:05:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "50003",
  "message": "工具调用失败",
  "data": null
}
```

---

### 10.2 查询可用资料源列表

```text
GET /deep/research/tools/providers
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "query": {
    "page": 1,
    "size": 20,
    "providerType": "ACADEMIC"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `20` |
| `query.providerType` | 提供方类型筛选 | string | 否 | `"ACADEMIC"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 20,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "1",
        "name": "OPENALEX",
        "displayName": "OpenAlex",
        "providerType": "ACADEMIC",
        "authType": "NONE",
        "baseUrl": "https://api.openalex.org",
        "enabled": true,
        "config": {
          "timeoutMs": 10000,
          "rateLimitPerMinute": 60
        },
        "createdAt": "2026-12-08 09:00:00.000000 +00:00",
        "updatedAt": "2026-12-08 09:00:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 提供方 ID | string | `1` |
| `data.items[].name` | 系统标识 | string | `"OPENALEX"` |
| `data.items[].displayName` | 展示名称 | string | `"OpenAlex"` |
| `data.items[].providerType` | 提供方类型 | string | `"ACADEMIC"` |
| `data.items[].authType` | 认证方式 | string | `"NONE"` |
| `data.items[].baseUrl` | 基础地址 | string | `"https://api.openalex.org"` |
| `data.items[].enabled` | 是否启用 | boolean | `true` |
| `data.items[].config.timeoutMs` | 超时时间 | number | `10000` |
| `data.items[].config.rateLimitPerMinute` | 每分钟限流 | number | `60` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 09:00:00.000000 +00:00"` |
| `data.items[].updatedAt` | 更新时间 | string | `"2026-12-08 09:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "50001",
  "message": "服务内部错误",
  "data": null
}
```

---

### 10.3 查询任务日志（管理员）

```text
GET /deep/research/admin/logs
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "query": {
    "page": 1,
    "size": 20,
    "taskId": "3001",
    "logType": "TOOL_CALL",
    "level": "ERROR"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `20` |
| `query.taskId` | 任务 ID 筛选 | string | 否 | `3001` |
| `query.logType` | 日志类型筛选 | string | 否 | `"TOOL_CALL"` |
| `query.level` | 日志级别筛选 | string | 否 | `"ERROR"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 20,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "12001",
        "logType": "TOOL_CALL",
        "taskId": "3001",
        "agentNodeId": "4001",
        "toolName": "WEB_SEARCH",
        "level": "ERROR",
        "message": "网页搜索接口超时",
        "requestSummary": "{\"keyword\":\"多 Agent 调研\"}",
        "responseSummary": null,
        "createdAt": "2026-12-08 12:04:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 日志 ID | string | `12001` |
| `data.items[].logType` | 日志类型 | string | `"TOOL_CALL"` |
| `data.items[].taskId` | 任务 ID | string | `3001` |
| `data.items[].agentNodeId` | Agent 节点 ID | number / null | `4001` |
| `data.items[].toolName` | 工具名称 | string / null | `"WEB_SEARCH"` |
| `data.items[].level` | 日志级别 | string | `"ERROR"` |
| `data.items[].message` | 日志内容 | string | `"网页搜索接口超时"` |
| `data.items[].requestSummary` | 脱敏请求摘要 | string / null | `"{\"keyword\":...}"` |
| `data.items[].responseSummary` | 响应摘要 | string / null | `null` |
| `data.items[].createdAt` | 创建时间 | string | `"2026-12-08 12:04:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "仅管理员可访问",
  "data": null
}
```

---

### 10.4 查询审计日志（管理员）

```text
GET /deep/research/admin/audit-logs
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  },
  "query": {
    "page": 1,
    "size": 20,
    "userId": "1001",
    "action": "LOGIN"
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |
| `query.page` | 页码 | number | 否 | `1` |
| `query.size` | 每页条数 | number | 否 | `20` |
| `query.userId` | 用户 ID 筛选 | string | 否 | `1001` |
| `query.action` | 操作类型筛选 | string | 否 | `"LOGIN"` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "page": 1,
    "size": 20,
    "total": 1,
    "pages": 1,
    "items": [
      {
        "id": "13001",
        "userId": "1001",
        "action": "LOGIN",
        "resourceType": "USER",
        "resourceId": "1001",
        "detail": {
          "loginResult": "SUCCESS"
        },
        "ipAddress": "127.0.0.1",
        "createdAt": "2026-12-08 10:00:00.000000 +00:00"
      }
    ]
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.items[].id` | 审计 ID | string | `13001` |
| `data.items[].userId` | 操作用户 ID | number / null | `1001` |
| `data.items[].action` | 操作类型 | string | `"LOGIN"` |
| `data.items[].resourceType` | 资源类型 | string / null | `"USER"` |
| `data.items[].resourceId` | 资源 ID | string / null | `"1001"` |
| `data.items[].detail.loginResult` | 脱敏详情 | string | `"SUCCESS"` |
| `data.items[].ipAddress` | 操作 IP | string / null | `"127.0.0.1"` |
| `data.items[].createdAt` | 操作时间 | string | `"2026-12-08 10:00:00.000000 +00:00"` |

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "仅管理员可访问",
  "data": null
}
```

---

### 10.5 查询运行指标（管理员）

```text
GET /deep/research/admin/metrics
```

#### 请求示例

```json
{
  "headers": {
    "Authorization": "Bearer eyJhbGciOiJIUzI1NiJ9..."
  }
}
```

#### 请求字段说明

| 字段 | 含义 | 类型 | 是否必填 | 示例 |
| --- | --- | --- | --- | --- |
| `headers.Authorization` | Bearer Token | string | 是 | `"Bearer eyJhbGci..."` |

#### 成功响应示例

```json
{
  "code": "0",
  "message": "ok",
  "data": {
    "timestamp": "2026-12-08 15:10:00.000000 +00:00",
    "activeTasks": 3,
    "completedTasks": 128,
    "failedTasks": 7,
    "averageTaskDurationMs": 185000,
    "tokenUsageTotal": 4820000,
    "toolCallTotal": 3921,
    "exportSuccessRate": 0.99
  }
}
```

#### 成功响应字段说明

| 字段路径 | 含义 | 类型 | 示例 |
| --- | --- | --- | --- |
| `data.timestamp` | 指标时间 | string | `"2026-12-08 15:10:00.000000 +00:00"` |
| `data.activeTasks` | 运行中任务数 | number | `3` |
| `data.completedTasks` | 已完成任务数 | number | `128` |
| `data.failedTasks` | 失败任务数 | number | `7` |
| `data.averageTaskDurationMs` | 平均任务耗时，毫秒 | number | `185000` |
| `data.tokenUsageTotal` | 累计 Token 使用量 | number | `4820000` |
| `data.toolCallTotal` | 累计工具调用次数 | number | `3921` |
| `data.exportSuccessRate` | 导出成功率 | number | `0.99` |

#### 失败响应示例

```json
{
  "code": "40301",
  "message": "仅管理员可访问",
  "data": null
}
```

---

## 11. 从输入到输出：谁在干活

| 步骤 | 动作 | 执行者 | 说明 |
| --- | --- | --- | --- |
| 1 | 用户输入主题与条件 | 用户 + Web 前端 | 前端校验并调用 Gateway |
| 2 | 鉴权与路由 | Gateway | 校验 JWT，转发到对应服务 |
| 3 | 创建专题与任务 | Orchestrator → Data Service | 状态 `CREATED` |
| 4 | 发送任务消息 | Orchestrator → RabbitMQ | 异步解耦 |
| 5 | 消费任务 | Orchestrator | 状态 `PLANNING` |
| 6 | 生成调研计划 | Python Agent Worker / LangGraph 规划节点 | LangChain 调用 DashScope |
| 7 | 保存计划 | Orchestrator → Data Service | 写入 `research_plan` |
| 8 | 并行检索 | Python Agent Worker / LangGraph 检索节点 | 调 Java Tool Service |
| 9 | 调用外部工具 | Tool Service | 权威库/免费源/网页/PDF 解析/MCP 工具网关 |
| 10 | 保存原始资料 | Tool Service → Data Service | 写入 `source_material` |
| 11 | 去重与评分 | Python Agent Worker / LangGraph 评估节点 | 更新评分与过滤原因 |
| 12 | 解析与向量化 | Tool Service | 分块、Embedding、写 `document_chunk` |
| 13 | 文档精读 | Python Agent Worker / LangGraph 精读节点 | RAG 查询 + 结构化抽取 |
| 14 | 观点融合 | Python Agent Worker / LangGraph 融合节点 | 形成共识与分歧 |
| 15 | 生成报告 | Python Agent Worker / LangGraph 写作节点 | 生成 Markdown 与证据引用 |
| 16 | 校验报告 | Python Agent Worker / LangGraph 校验节点 | 检查引用与格式 |
| 17 | 必要时补检 | Orchestrator | Loop 回检索节点 |
| 18 | 完成任务 | Orchestrator | 状态 `COMPLETED` |
| 19 | 用户查看报告 | Web 前端 | 经 Gateway 拉取 |
| 20 | 用户导出 | Export Service | 按用户指定格式生成一个文件，未指定默认 PDF，上传 MinIO |

---

## 12. 接口安全要求

- 所有业务接口必须校验 JWT，登录接口除外；
- 所有资源查询必须带用户隔离条件，禁止仅凭 ID 访问；
- 凭据接口返回时必须脱敏；
- 管理接口仅 `ADMIN` 可访问；
- 上传接口限制文件类型、大小与页数；
- 导出下载链接使用 MinIO 预签名 URL，设置短有效期；
- Gateway 注入的用户身份 Header 必须覆盖客户端传入的同名 Header，防止伪造身份。

---

## 13. 调试建议

1. 启动 `docker compose up -d` 拉起中间件。
2. 启动 Java 后端服务，确认 Nacos 注册成功。
3. 启动 Python Agent Worker，确认 `/docs` 与 `/openapi.json` 可访问。
4. 打开 `http://localhost:8080/swagger-ui/index.html`。
5. 先调用 `/deep/research/auth/login` 获取 Token。
6. 在 Swagger UI 点击 Authorize，填入 `Bearer {token}`。
7. 按“专题 → 任务 → 报告 → 导出”顺序调试。
8. 查看 `/actuator/health`、RabbitMQ 与 MinIO 控制台确认链路正常。
9. 调试多 Agent 链路时，同时查看 Python Agent Worker 的 LangGraph 节点日志与 `agent_node_record` 数据。

