# DeepResearch Agents 接口文档

> 项目标识：deep-research-agents
> 版本：v1.0.0
> 更新日期：2026-12-05
> 说明：维护 REST API、接口约定与调试方式。

## 1. 接口文档依赖

### 1.1 MVC 服务

适用于 `orchestrator`、`agent-worker`、`tool-service`、`data-service`、`export-service`：

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.10.1</version>
</dependency>
```

### 1.2 WebFlux 服务

适用于 `gateway`：

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webflux-ui</artifactId>
    <version>2.10.1</version>
</dependency>
```

### 1.3 访问地址

| 用途 | 地址 |
| --- | --- |
| Swagger UI | `http://{host}:8080/swagger-ui/index.html` |
| OpenAPI JSON | `http://{host}:8080/v3/api-docs` |

网关聚合各服务文档时，可在 Gateway 配置 `springdoc.swagger-ui.urls`，将各服务的 `/v3/api-docs` 注册为不同分组。

## 2. Controller 注解规范

| 注解 | 使用位置 | 作用 |
| --- | --- | --- |
| `@Tag` | Controller 类 | 接口分组名称 |
| `@Operation` | 方法 | 接口摘要与描述 |
| `@Parameter` | 方法参数 | 参数说明 |
| `@RequestBody` | DTO 参数 | 请求体描述 |
| `@ApiResponse` | 方法 | 响应码说明 |
| `@Schema` | DTO 字段 | 字段含义与示例 |
| `@SecurityRequirement` | 方法或类 | 标注需要 Bearer Token |
| `@Hidden` | 方法 | 隐藏内部接口 |

示例：

```java
@Tag(name = "调研专题", description = "专题创建、查询与删除")
@RestController
@RequestMapping("/topics")
@SecurityRequirement(name = "bearerAuth")
public class TopicController {

    @Operation(summary = "创建调研专题")
    @ApiResponse(responseCode = "200", description = "创建成功")
    @PostMapping
    public Result<Long> create(@RequestBody @Valid TopicCreateRequest request) {
        return Result.ok(topicService.create(request));
    }
}
```

> Gateway 会剥离外部路径中的 `/deep/research` 前缀，因此服务内部 Controller 使用 `/topics`、`/tasks` 等路径，不再重复携带 `/deep/research`。

## 3. 通用约定

### 3.1 Base URL

- 通过网关访问：`http://{host}:8080/deep/research/...`
- 外部接口示例：`http://{host}:8080/deep/research/topics`
- Gateway 转发到服务内部时剥离 `/deep/research` 前缀，例如 `/deep/research/topics` 转发为 `/topics`。
- 服务内部直连：由 Nacos 服务名 + OpenFeign 调用，不经过网关。

### 3.2 统一响应

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

非成功响应：

```json
{
  "code": "40301",
  "message": "无权访问该资源",
  "data": null
}
```

### 3.3 请求约定

| 项目 | 约定 |
| --- | --- |
| Content-Type | `application/json;charset=UTF-8` |
| 鉴权 | `Authorization: Bearer {JWT}` |
| 分页 | `page`（从 1 开始）、`size`、`sort` |
| 时间 | ISO-8601，例如 `2026-12-05T10:00:00Z` |
| 幂等 | 创建任务/导出任务可传 `Idempotency-Key` |
| 语言 | 中文响应，错误码英文 PascalCase |

### 3.4 错误码

| 错误码 | 含义 |
| --- | --- |
| `0` | 成功 |
| `40001` | 参数校验失败 |
| `40101` | 未登录或 Token 失效 |
| `40301` | 无权限访问资源 |
| `40401` | 资源不存在 |
| `40901` | 任务状态冲突 |
| `42901` | 外部接口限流 |
| `50001` | 服务内部错误 |
| `50002` | 模型调用失败 |
| `50003` | 工具调用失败 |
| `50004` | 用户凭据无效 |
| `50005` | 导出失败 |

## 4. 认证与用户

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/deep/research/auth/login` | 用户登录，返回 JWT |
| POST | `/deep/research/auth/logout` | 用户登出 |
| GET | `/deep/research/users/me` | 获取当前用户信息 |
| PUT | `/deep/research/users/me/profile` | 更新用户资料 |

登录请求示例：

```json
{
  "username": "researcher",
  "password": "******"
}
```

## 5. 调研专题

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/deep/research/topics` | 创建专题 |
| GET | `/deep/research/topics` | 分页查询我的专题 |
| GET | `/deep/research/topics/{topicId}` | 查询专题详情 |
| PUT | `/deep/research/topics/{topicId}` | 更新专题 |
| DELETE | `/deep/research/topics/{topicId}` | 删除专题 |
| POST | `/deep/research/topics/{topicId}/materials/attach` | 将已有资料追加到专题 |

创建专题请求示例：

```json
{
  "name": "多 Agent 调研框架综述",
  "topic": "对比主流多 Agent 调研框架的架构与适用性",
  "timeRange": {
    "from": "2022-01-01",
    "to": "2026-12-05"
  },
  "preferredSources": ["CNKI", "OPENALEX", "WEB_SEARCH", "LOCAL_PDF"],
  "excludeKeywords": ["论文代写", "商业推广"]
}
```

## 6. 调研任务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/deep/research/tasks` | 发起调研任务 |
| GET | `/deep/research/tasks/{taskId}` | 查询任务状态 |
| GET | `/deep/research/tasks` | 分页查询任务 |
| POST | `/deep/research/tasks/{taskId}/cancel` | 取消任务 |
| POST | `/deep/research/tasks/{taskId}/retry` | 失败后重试 |
| GET | `/deep/research/tasks/{taskId}/nodes` | 查询 Agent 节点记录 |
| GET | `/deep/research/tasks/{taskId}/events` | 查询任务事件 |
| GET | `/deep/research/tasks/{taskId}/progress` | 查询进度（轮询/SSE） |

发起任务请求示例：

```json
{
  "topicId": 1001,
  "maxRetrievalRounds": 2,
  "enableWebSearch": true,
  "enablePaidSources": true,
  "mcpTools": ["PDF_PARSER", "WEB_SEARCH"]
}
```

任务状态枚举：

`CREATED`、`PLANNING`、`RETRIEVING`、`EVALUATING`、`READING`、`FUSING`、`WRITING`、`VALIDATING`、`COMPLETED`、`RETRYING`、`FAILED`、`CANCELLED`。

## 7. 资料与知识库

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/deep/research/topics/{topicId}/materials/upload` | 上传 PDF |
| GET | `/deep/research/topics/{topicId}/materials` | 查询专题资料 |
| GET | `/deep/research/materials/{materialId}` | 查询资料详情 |
| DELETE | `/deep/research/materials/{materialId}` | 删除资料 |
| GET | `/deep/research/materials/{materialId}/chunks` | 查询文档分片 |
| POST | `/deep/research/materials/{materialId}/reindex` | 重新分块与向量化 |

上传 PDF 使用 `multipart/form-data`，字段名 `file`。

## 8. 调研计划与报告

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/deep/research/tasks/{taskId}/plan` | 查询调研计划 |
| GET | `/deep/research/tasks/{taskId}/report` | 查询报告 |
| GET | `/deep/research/reports/{reportId}` | 查询报告详情 |
| GET | `/deep/research/reports/{reportId}/versions` | 查询报告快照 |
| GET | `/deep/research/reports/{reportId}/evidence` | 查询证据引用 |
| GET | `/deep/research/reports/{reportId}/export` | 创建导出任务 |

报告响应示例：

```json
{
  "reportId": 5001,
  "taskId": 3001,
  "title": "多 Agent 调研框架综述",
  "contentMd": "# 摘要\n...",
  "version": 1,
  "status": "COMPLETED",
  "evidenceCount": 38
}
```

## 9. 导出任务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/deep/research/exports` | 创建导出任务 |
| GET | `/deep/research/exports/{exportId}` | 查询导出状态 |
| GET | `/deep/research/exports/{exportId}/download` | 获取下载链接 |

创建导出请求：

```json
{
  "reportId": 5001,
  "format": "DOCX"
}
```

`format` 为可选字段：

- 用户指定时，按指定格式生成**一个**文件。
- 用户未指定时，默认导出 `PDF`。

格式枚举：`MD`、`TXT`、`DOCX`、`PDF`。

导出流程：

1. 用户创建导出任务；未传 `format` 时服务端按 `PDF` 处理，返回 `exportId`。
2. Orchestrator 发送 `ExportRequested` 消息到 RabbitMQ。
3. `export-service` 消费消息，从 Data Service 拉取报告。
4. 按最终格式生成单个文件并上传到 MinIO。
5. 更新 `export_task` 状态与 `file_url`。
6. 用户通过下载接口获取预签名 URL。

## 10. 用户凭据管理

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/deep/research/credentials` | 查询我的凭据列表（脱敏） |
| POST | `/deep/research/credentials` | 新增凭据 |
| PUT | `/deep/research/credentials/{credentialId}` | 更新凭据 |
| DELETE | `/deep/research/credentials/{credentialId}` | 删除凭据 |
| POST | `/deep/research/credentials/{credentialId}/validate` | 校验凭据有效性 |

新增凭据请求：

```json
{
  "provider": "CNKI",
  "apiKey": "user-provided-secret"
}
```

响应中只返回脱敏信息，如 `keyTail: "****abcd"`。

## 11. 工具与管理接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/deep/research/tools/health` | 工具服务健康检查 |
| GET | `/deep/research/tools/providers` | 可用资料源列表 |
| GET | `/deep/research/admin/logs` | 查询任务日志（管理员） |
| GET | `/deep/research/admin/audit-logs` | 查询审计日志（管理员） |
| GET | `/deep/research/admin/metrics` | 查询运行指标（管理员） |

## 12. 从输入到输出：谁在干活

| 步骤 | 动作 | 执行者 | 说明 |
| --- | --- | --- | --- |
| 1 | 用户输入主题与条件 | 用户 + Web 前端 | 前端校验并调用网关 |
| 2 | 鉴权与路由 | Gateway | 校验 JWT，转发到 Orchestrator |
| 3 | 创建专题与任务 | Orchestrator → Data Service | 状态 `CREATED` |
| 4 | 发送任务消息 | Orchestrator → RabbitMQ | 异步解耦 |
| 5 | 消费任务 | Orchestrator | 状态 `PLANNING` |
| 6 | 生成调研计划 | Agent Worker / 规划 Agent | 调用 DashScope |
| 7 | 保存计划 | Orchestrator → Data Service | 写入 `research_plan` |
| 8 | 并行检索 | Agent Worker / 检索 Agent | 调 Tool Service |
| 9 | 调用外部工具 | Tool Service | 权威库/免费源/网页/PDF 解析/MCP 工具网关 |
| 10 | 保存原始资料 | Tool Service → Data Service | 写入 `source_material` |
| 11 | 去重与评分 | Agent Worker / 评估 Agent | 更新评分与过滤原因 |
| 12 | 解析与向量化 | Tool Service | 分块、Embedding、写 `document_chunk` |
| 13 | 文档精读 | Agent Worker / 精读 Agent | RAG 查询 + 结构化抽取 |
| 14 | 观点融合 | Agent Worker / 融合比对 Agent | 形成共识与分歧 |
| 15 | 生成报告 | Agent Worker / 写作 Agent | 生成 Markdown 与证据引用 |
| 16 | 校验报告 | Agent Worker / 校验 Agent | 检查引用与格式 |
| 17 | 必要时补检 | Orchestrator | Loop 回检索节点 |
| 18 | 完成任务 | Orchestrator | 状态 `COMPLETED` |
| 19 | 用户查看报告 | Web 前端 | 经 Gateway 拉取 |
| 20 | 用户导出 | Export Service | 按用户指定格式生成一个文件，未指定默认 PDF，上传 MinIO |

## 13. 接口安全要求

- 所有业务接口必须校验 JWT。
- 所有资源查询必须带用户隔离条件，禁止仅凭 ID 访问。
- 凭据接口返回时必须脱敏。
- 管理接口仅 `ADMIN` 可访问。
- 上传接口限制文件类型、大小与页数。
- 导出下载链接使用 MinIO 预签名 URL，设置短有效期。

## 14. 调试建议

1. 启动 `docker compose up -d` 拉起中间件。
2. 启动各后端服务，确认 Nacos 注册成功。
3. 打开 `http://localhost:8080/swagger-ui/index.html`。
4. 先调用 `/auth/login` 获取 Token。
5. 在 Swagger UI 点击 Authorize，填入 `Bearer {token}`。
6. 按“专题 → 任务 → 报告 → 导出”顺序调试。
7. 查看 `/actuator/health` 与 RabbitMQ/MinIO 控制台确认链路正常。
