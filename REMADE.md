# DeepResearch Agents

> 深度调研智能体平台
> 项目标识：deep-research-agents
> 版本：v1.1.0（需求基线 + 用户决策）
> 更新日期：2026-12-05
> 文档：REMADE.md（项目说明文档，沿用当前命名约定）

## 目录

- [0. 文档约定](#0-文档约定)
- [1. 项目概述](#1-项目概述)
- [2. 背景与痛点](#2-背景与痛点)
- [3. 业务目标与成功指标](#3-业务目标与成功指标)
- [4. 用户场景与核心流程](#4-用户场景与核心流程)
- [5. 功能需求](#5-功能需求)
- [6. 业务流程与状态机](#6-业务流程与状态机)
- [7. 总体架构](#7-总体架构)
- [8. Agent 设计](#8-agent-设计)
- [9. RAG 与工具设计](#9-rag-与工具设计)
- [10. 技术栈](#10-技术栈)
- [11. 模块与代码结构](#11-模块与代码结构)
- [12. 数据模型](#12-数据模型)
- [13. 接口文档](#13-接口文档)
- [14. 安全与合规](#14-安全与合规)
- [15. 非功能需求](#15-非功能需求)
- [16. 配置与环境变量](#16-配置与环境变量)
- [17. 部署与运维](#17-部署与运维)
- [18. 测试与验收](#18-测试与验收)
- [19. 实施路线](#19-实施路线)
- [20. 风险与应对](#20-风险与应对)
- [21. 术语表](#21-术语表)
- [22. 架构决策记录](#22-架构决策记录)
- [23. 待确认问题与项目决策](#23-待确认问题与项目决策)
- [24. 维护约定](#24-维护约定)
- [25. 名词解释与学习地图](#25-名词解释与学习地图)
- [26. 问题答疑与变更记录](#26-问题答疑与变更记录)

## 0. 文档约定

### 0.1 当前状态

本文是 **需求基线与目标架构说明**，不是已完成功能清单。当前代码基座尚未落地，文中技术栈与模块划分表示“目标实现方式”，不表示代码已存在。

v1.1.0 根据用户反馈更新了以下关键决策：

- 支持用户提供自有 API Key 接入知网/万方等权威平台。
- 报告支持 Markdown、TXT、DOCX、PDF 多格式导出；用户指定格式，未指定时默认 PDF。
- 多 Agent 不拆成多个微服务，统一在 `agent-worker` 内编排。
- Agent 编排框架确定为 Spring AI Alibaba Agent Framework（Graph / Supervisor / Routing）。
- 明确多用户隔离为线上必选项。
- 大模型供应商确定为阿里云百炼 DashScope。
- 消息队列确定引入 RabbitMQ。
- 外部工具计划通过 MCP 协议统一接入，不限于 PDF 解析。
- API 文档从本文移除，独立为 `API.md`。

### 0.2 状态词

| 状态词 | 含义 |
| --- | --- |
| 已确定 | 已由项目需求或技术约定明确，后续变更需评审 |
| 建议 | 基于当前需求给出的推荐方案，可随实现调整 |
| 待定 | 需要进一步调研、评审或依赖外部条件后确定 |

### 0.3 优先级

| 优先级 | 含义 |
| --- | --- |
| P0 | 首个可用版本必须具备 |
| P1 | 提升完整度与体验，第二阶段补齐 |
| P2 | 进阶能力，视资源与反馈安排 |

## 1. 项目概述

### 1.1 一句话定义

DeepResearch Agents 是一个面向科研、技术预研与行业情报分析的 **多 Agent 深度调研平台**：用户给出调研主题与约束条件，系统自动完成资料检索、质量过滤、文档精读、观点比对与结构化报告生成，并为每个结论保留可追溯的证据来源。

### 1.2 与“知网/万方检索”的差异 

知网/万方本质上是**文献数据库检索工具**：用户输入关键词，系统返回题录、摘要与下载入口，后续的筛选、精读、比对、综述写作主要由人完成。

本项目不是替代数据库，而是把数据库当作**资料来源之一**，在其之上增加一条自动化研究链路：

| 对比项 | 知网/万方检索 | DeepResearch Agents |
| --- | --- | --- |
| 交互目标 | 找到文献 | 完成一次调研任务 |
| 输入 | 关键词/筛选条件 | 调研主题、目标、时间范围、资料偏好、排除条件 |
| 输出 | 文献列表 | 带证据引用的结构化调研报告 |
| 资料范围 | 平台自有库 | 权威库（用户 Key）+ 开放学术源 + 网页 + 本地 PDF |
| 筛选 | 用户人工判断 | 评估 Agent 自动去重、打分、过滤 |
| 精读 | 用户逐篇阅读 | RAG 分块检索 + 结构化抽取 |
| 观点比对 | 用户手工整理 | 融合比对 Agent 识别共识与分歧 |
| 引用 | 导出题录 | 结论级证据绑定，可追溯到片段 |
| 迭代 | 用户再次检索 | 证据不足时自动触发补检 |
| 过程记录 | 基本无 | 任务状态、Agent 节点、工具调用日志完整留存 |

一句话概括：**知网/万方是“图书馆目录与全文库”，本项目是“会查资料、会筛资料、会读资料、会写报告并给出证据的调研助理”。**

### 1.3 目标用户

| 用户角色 | 典型诉求 |
| --- | --- |
| 科研人员 | 快速梳理某一方向的研究现状、方法与局限 |
| 技术预研工程师 | 对比技术路线、工具选型与行业实践 |
| 行业分析师 | 汇总公开资料，形成带证据的趋势判断 |
| 学生与知识工作者 | 辅助完成文献综述、开题调研与知识整理 |

### 1.4 项目边界

**范围内：**

- 公开学术数据源、公开网页资料、用户本地 PDF。
- 支持用户使用自有 API Key 接入知网/万方等权威平台。
- 多Agent协同调研流程。
- RAG 文档精读与证据引用。
- 调研专题、任务、资料、日志、报告的持久化与回溯。
- 报告预览与多格式导出：Markdown、TXT、DOCX、PDF。
- 多用户隔离与用户私有凭据管理。

**范围外：**

- 项目不内置、不共享知网/万方账号，也不绕过付费墙。
- 用户自有 Key 仅用于其本人发起的检索请求。
- 不抓取受版权保护站点或绕过访问控制。
- 不承诺学术结论真实性，不替代人工同行评审。
- 不支持论文代写、商业投资决策担保等场景。
- 首期不做多人实时协作与复杂审批流。

## 2. 背景与痛点

### 2.1 人工深度调研的痛点

| 痛点 | 表现 | 本项目的应对 |
| --- | --- | --- |
| 信息分散 | 学术库、网页、本地文档需要分别查找 | 多源资料统一汇聚到专题知识库 |
| 权威库门槛 | 绝大多数文献在知网/万方等平台 | 支持用户自带 Key 接入权威平台 |
| 筛选成本高 | 大量结果与主题无关或质量低下 | 评估 Agent 做相关性打分与质量过滤 |
| 精读耗时长 | 长文档难以快速提取方法与结论 | 文档分块 + RAG 精读 + 结构化抽取 |
| 观点冲突难处理 | 不同资料结论不一致 | 融合比对 Agent 识别共识与分歧 |
| 引用易出错 | 人工整理引用容易遗漏或错配 | 报告段落绑定证据片段与来源 ID |
| 链路难追溯 | 不知道结论如何得出 | 留存 Agent 节点记录与工具调用日志 |
| 输出格式单一 | 只有 Markdown 不便于交付 | 支持 MD/TXT/DOCX/PDF 导出 |

### 2.2 为什么不用单一大模型问答

单一大模型问答存在三类结构性问题：

1. **上下文窗口有限**：无法同时精读大量长文档。
2. **主动检索能力弱**：默认依赖已有上下文，难以主动发起多轮检索。
3. **过程不可审计**：难以回答“这个结论来自哪篇资料”。

因此本项目采用“规划 → 检索 → 评估 → 精读 → 融合 → 写作 → 校验”的多 Agent 流水线，并由编排中心控制迭代与回溯。

## 3. 业务目标与成功指标

### 3.1 业务目标

1. 提供统一入口，用户输入调研主题与筛选条件即可发起完整调研任务。
2. 支持权威库（用户 Key）、开放学术源、公开网页与本地 PDF 四类资料来源。
3. 自动完成去重、相关性评分、质量过滤与文本清洗。
4. 对长文档进行分块、向量化与 RAG 精读。
5. 多 Agent 协同完成信息交叉校验，梳理现状、路线、观点与局限。
6. 生成结构化调研报告，附带来源索引与证据片段。
7. 报告支持 Markdown、TXT、DOCX、PDF 导出，用户指定格式，未指定时默认 PDF。
8. 持久化专题、资料、任务、Agent 记录、工具日志与报告快照。
9. 编排层支持灵活增删 Agent 节点，适配不同调研模板。
10. 线上多用户资源隔离，用户私有凭据加密存储。

### 3.2 成功指标

| 指标 | 目标 | 说明 |
| --- | --- | --- |
| 任务完成率 | ≥ 90% | 正常输入下流程走完并产出报告 |
| 引用有效率 | ≥ 95% | 报告引用能解析到真实资料记录 |
| 去重准确率 | ≥ 90% | 标题/DOI/链接重复项可被识别 |
| 报告可读性 | 人工评审通过 | 结构完整、观点清晰、无明显自相矛盾 |
| 导出成功率 | ≥ 99% | 用户指定格式均能生成，未指定时按 PDF 生成 |
| 单任务耗时 | 待定 | 取决于资料数量、模型与检索源限速 |
| 单任务成本 | 待定 | 需按模型 Token 与检索调用统计 |

## 4. 用户场景与核心流程

### 4.1 主用户旅程

1. 用户登录系统。
2. 创建调研专题，填写主题、时间范围、资料类型偏好、排除条件。
3. 配置个人学术检索 API Key（可选），系统加密保存。
4. 用户可选上传 PDF 作为补充资料。
5. 系统创建异步调研任务并进入编排流程。
6. 规划 Agent 拆解调研目标，生成检索关键词与执行计划。
7. 检索 Agent 调用权威库/开放学术源/网页/PDF 工具拉取资料。
8. 评估 Agent 对资料去重、相关性打分与质量过滤。
9. RAG 模块对入选文档分块、向量化并抽取结构化信息。
10. 融合比对 Agent 对比多方观点，识别共识、分歧与证据强弱。
11. 写作 Agent 生成结构化报告，并绑定来源与证据片段。
12. 校验 Agent 检查引用完整性与格式，必要时触发补充检索。
13. 用户查看任务状态、报告预览、来源列表与执行日志。
14. 用户指定导出格式（Markdown/TXT/DOCX/PDF）；未指定时系统默认导出 PDF。
15. 用户可追加资料后重新调研，或查看历史报告快照。

### 4.2 异常分支

| 异常 | 系统行为 |
| --- | --- |
| 用户 Key 无效或过期 | 标记该资料源不可用，降级到免费源，并记录日志 |
| 外部检索接口超时/限流 | 重试、降级到备用检索源，并记录工具日志 |
| 资料质量普遍偏低 | 评估 Agent 标记证据不足，触发补充检索 |
| 文档解析失败 | 标记单篇资料失败，不中断整体任务 |
| 模型调用失败 | 按节点重试；超过阈值后任务失败并保留上下文 |
| 观点冲突严重 | 报告中显式呈现分歧，不强行给出单一结论 |
| 用户取消任务 | 终止后续节点，保留已完成节点记录 |
| 导出失败 | 记录导出任务失败原因，允许重试 |

## 5. 功能需求

### 5.1 功能全景

| 编号 | 功能域 | 说明 | 优先级 |
| --- | --- | --- | --- |
| F01 | 专题管理 | 创建、查询、重命名、删除调研专题 | P0 |
| F02 | 任务发起 | 根据专题约束创建调研任务 | P0 |
| F03 | 多源检索 | 权威库（用户 Key）、开放学术源、网页搜索、本地 PDF | P0 |
| F04 | 资料预处理 | 去重、相关性评分、质量过滤、文本清洗 | P0 |
| F05 | RAG 精读 | 分块、向量化、相似检索、结构化抽取 | P0 |
| F06 | 多 Agent 编排 | 规划、检索、评估、精读、融合、写作、校验节点流转 | P0 |
| F07 | 任务与日志 | 异步执行、状态追踪、节点与工具日志 | P0 |
| F08 | 报告输出 | 结构化报告预览与按用户指定格式导出，默认 PDF | P0 |
| F09 | 迭代补检 | 证据不足时自动追加检索轮次 | P1 |
| F10 | 流程模板 | 不同调研场景使用不同 Agent 组合 | P1 |
| F11 | 用户与权限 | 登录、角色与资源隔离 | P0 |
| F12 | 凭据管理 | 用户自有 API Key 加密存储与使用 | P0 |
| F13 | MCP 工具接入 | 通过 MCP 协议统一接入各类外部工具，不限于 PDF | P1 |
| F14 | 可视化流程 | 图形化展示 Agent 执行链路 | P2 |
| F15 | Agent 投票 | 多 Agent 对冲突结论投票裁决 | P2 |

### 5.2 专题管理

- 专题字段：名称、主题描述、时间范围、资料类型偏好、排除关键词、状态、所有者。
- 支持按专题查看历史任务、资料、报告与日志。
- 支持对已有专题追加资料并重新触发调研。
- 删除专题需二次确认，并按数据保留策略软删除或物理删除。

### 5.3 多源资料获取

| 来源 | 输入 | 输出 | 约束 |
| --- | --- | --- | --- |
| 权威学术库 | 用户 Key、关键词、时间范围 | 题录、摘要、DOI、链接 | 用户自带 Key，遵守平台条款 |
| 开放学术 API | 关键词、时间范围、领域过滤 | 标题、摘要、DOI、发布时间、原文链接 | 仅公开开放接口 |
| 网页搜索 | 关键词、站点白名单 | 标题、URL、摘要、发布时间 | 遵守 robots 与速率限制 |
| 本地 PDF | 文件、专题 ID | 文本、页码、元数据 | 文件大小与页数需限制 |
| MCP 工具网关 | 工具名、参数、用户上下文 | 各类外部工具执行结果 | 不限于 PDF；具体工具不可用时按降级策略处理 |

### 5.4 资料预处理

- 去重键：DOI、规范化 URL、标题相似度。
- 相关性评分：主题匹配度、关键词覆盖、语义相似度。
- 质量过滤：来源可信度、发布时间、内容完整度、广告/垃圾文本比例。
- 文本清洗：页眉页脚、水印、乱码、重复段落、超长空白。

### 5.5 RAG 精读

- 文档按页/章节/语义边界分块，保留页码与来源定位。
- 文本向量化后写入向量库，与 `document_chunk` 关联。
- 检索时结合向量相似度与关键词过滤，返回带来源的上下文片段。
- 结构化抽取字段：研究目标、方法、数据集、实验结论、局限性、可复用点。

### 5.6 多 Agent 协同编排

- **规划 Agent**：解析用户需求，拆解调研目标，生成检索计划与任务分配。
- **检索 Agent**：根据计划调用检索工具，批量拉取资料元数据。
- **评估 Agent**：打分、过滤、去重，判断可信度与相关性。
- **精读 Agent**：基于 RAG 对重点资料做结构化抽取。
- **融合比对 Agent**：对比不同来源观点，识别共识、分歧与证据强弱。
- **写作 Agent**：基于汇总证据生成结构化报告。
- **校验 Agent**：检查引用完整性、格式一致性与明显矛盾。
- 编排中心负责节点流转、状态推进、超时重试与迭代补检。

重要：这些 Agent **不是七个独立微服务**，而是 `agent-worker` 内的可插拔组件。Agent 编排框架确定为 **Spring AI Alibaba Agent Framework 1.1.2.0**，使用 Graph API 配合 Supervisor / Routing 模式；任务级状态流转由 Orchestrator 的轻量状态机与 RabbitMQ 事件驱动完成。详见第 7.2、8.2 与 8.3 节。

## 6. 业务流程与状态机

### 6.1 任务状态及含义

| 状态 | 含义 | 谁在处理 | 进入下一状态的条件 |
| --- | --- | --- | --- |
| `CREATED` | 任务已创建，尚未开始执行 | Orchestrator | 调度器消费任务消息 |
| `PLANNING` | 正在生成调研计划 | 规划 Agent | 输出结构化计划并落库 |
| `RETRIEVING` | 正在调用检索工具拉取资料 | 检索 Agent + Tool Service | 资料collected或本轮检索结束 |
| `EVALUATING` | 正在去重、评分与过滤 | 评估 Agent | 得到入选资料集合 |
| `READING` | 正在解析文档、分块、向量化与精读 | 精读 Agent + Tool Service | 得到结构化抽取结果 |
| `FUSING` | 正在比对多方观点 | 融合比对 Agent | 得到共识/分歧/证据强弱 |
| `WRITING` | 正在生成报告草稿 | 写作 Agent | 生成 Markdown 草稿 |
| `VALIDATING` | 正在校验引用与格式 | 校验 Agent | 校验通过，或触发补检 |
| `COMPLETED` | 任务完成，报告可查看与导出 | Orchestrator | 用户查看/导出 |
| `RETRYING` | 节点临时失败后重试 | Orchestrator | 重试成功回到原节点 |
| `FAILED` | 超过重试上限或不可恢复错误 | Orchestrator | 用户重试或人工介入 |
| `CANCELLED` | 用户主动取消 | Orchestrator | 保留已完成节点记录 |

### 6.2 数据主链路

```text
用户主题
  -> 调研专题
  -> 调研任务
  -> 调研计划
  -> 原始资料
  -> 清洗/去重/评分
  -> 入选资料
  -> 文档分块与向量
  -> 结构化抽取
  -> 融合观点集
  -> 报告草稿
  -> 校验后的报告
  -> 多格式导出文件
  -> 来源索引与任务日志
```

### 6.3 迭代补检

当出现以下情况时，编排中心可追加检索轮次：

- 入选资料数量低于阈值。
- 关键观点证据不足。
- 多个来源存在显著冲突。
- 用户指定时间范围内资料过少。

补检需设置最大轮次，避免无限循环与成本失控。

## 7. 总体架构

### 7.1 逻辑分层

| 层级 | 职责 |
| --- | --- |
| 接入层 | Web 前端、API 网关、鉴权、限流 |
| 编排调度层 | 任务创建、状态机、Agent 消息流转、重试与超时 |
| 多 Agent 协同层 | 规划、检索、评估、精读、融合、写作、校验 |
| 工具服务层 | 权威库/开放学术检索、网页搜索、MCP 工具网关、PDF 解析、向量检索、导出 |
| 数据持久层 | 业务库、向量库、缓存、对象存储 |
| 运维层 | 注册发现、配置中心、限流熔断、日志指标链路追踪 |

### 7.2 微服务拆分

| 服务 | 职责 | 是否必须 | 拆分理由 |
| --- | --- | --- | --- |
| `deep-research-gateway` | 统一入口、路由、鉴权、限流 | 是 | 隔离外部流量与内部服务 |
| `deep-research-orchestrator` | 任务状态机与 Agent 流程编排 | 是 | 调度逻辑变化频繁，需独立演进 |
| `deep-research-agent-worker` | 具体 Agent 执行 | 是 | 可横向扩容，承载模型调用与长耗时任务 |
| `deep-research-tool-service` | 外部检索、MCP 工具网关、PDF 解析、RAG 工具 | 是 | 外部 IO 密集，需隔离故障与限速 |
| `deep-research-data-service` | 专题/任务/资料/日志/报告持久化 | 是 | 数据访问统一收敛 |
| `deep-research-export-service` | 按用户指定格式异步导出，默认 PDF | 是 | 导出耗时且依赖外部转换组件 |
| `deep-research-common` | 公共响应、异常、常量、工具 | 是 | 复用基础模型，非独立服务 |

**为什么不把每个 Agent 拆成独立微服务？**

| 方案 | 优点 | 问题 |
| --- | --- | --- |
| 按职责拆分（推荐） | 服务数量少、边界稳定、上下文传递成本低 | Agent 粒度扩展性受限 |
| 每个 Agent 一个服务 | 可独立扩容/隔离 | 服务爆炸、网络调用增多、上下文序列化复杂、状态一致性难、排障困难 |

结论：当前采用**按职责拆分**。Agent 作为 `agent-worker` 内的组件存在。只有当某个 Agent 出现以下情况时才考虑独立成服务：

- 需要特殊资源（GPU、沙箱、独立模型）。
- 需要独立团队维护或独立发布。
- 故障影响面必须强隔离。
- 有明显的独立扩容收益。

## 8. Agent 设计

### 8.1 Agent 角色表

| Agent | 主要输入 | 主要输出 | 依赖工具 | 关键约束 |
| --- | --- | --- | --- | --- |
| 规划 Agent | 专题主题、约束条件 | 检索计划、关键词、子任务列表 | LLM | 输出结构化 JSON，计划可执行 |
| 检索 Agent | 检索计划 | 原始资料列表 | 学术 API、网页搜索、MCP 工具 | 遵守速率限制，记录失败原因 |
| 评估 Agent | 原始资料、主题 | 入选资料、评分、过滤原因 | LLM、规则引擎 | 评分可解释，不直接丢弃证据链 |
| 精读 Agent | 入选文档、检索片段 | 结构化抽取结果 | RAG、PDF 解析、MCP 工具 | 保留页码/段落定位 |
| 融合比对 Agent | 多篇结构化结果 | 共识、分歧、证据强弱 | LLM | 不强行统一矛盾观点 |
| 写作 Agent | 观点集、证据索引 | 报告草稿 | LLM | 按模板输出，引用可解析 |
| 校验 Agent | 报告草稿、证据索引 | 校验结果、修正建议 | 规则、LLM | 检查引用完整性与格式 |

### 8.2 编排模式的具体细节

**编排（Orchestration）** 指的是：决定“谁在什么时候做什么、输入是什么、输出给谁、失败怎么办、是否需要循环”。如果没有编排，代码通常会变成大量 `if-else` 串联，难以维护和扩展。

Spring AI Alibaba 中常见的编排抽象：

- **Node（节点）**：一个可执行单元，例如“检索 Agent 节点”“PDF 解析工具节点”。
- **Edge（边）**：节点之间的流转关系。
- **State（状态）**：在节点间传递的共享数据，例如任务 ID、资料列表、观点集。
- **Conditional Edge（条件边）**：根据条件决定走向，例如“证据不足则回到检索节点”。
- **Aggregation（聚合）**：多个并行节点结果如何合并，例如 AllOf（全部完成）或 AnyOf（任一完成）。

常见模式：

| 模式 | 通俗解释 | 本项目使用场景 |
| --- | --- | --- |
| Sequential | 按顺序一步一步做 | 规划 → 检索 → 评估 → 写作 |
| Parallel | 多件事同时做 | 同时调用权威库、开放源、网页搜索 |
| Routing | 先判断任务类型，再选路径 | 文献综述走学术源，技术选型走网页源 |
| Supervisor | 一个“主管”Agent 调度子 Agent | 主管决定是否补检、是否进入写作 |
| Loop | 条件不满足就重复某段流程 | 证据不足时重复“检索 → 评估” |
| Human-in-the-loop | 关键节点暂停等用户确认 | 报告生成前让用户确认资料范围（P2） |

本项目默认编排示意：

```text
用户主题
  -> Supervisor（判断任务类型）
  -> Routing（选择资料源组合）
  -> Planning Agent
  -> Parallel Retrieval（权威库/开放源/网页/本地PDF）
  -> Evaluation Agent
  -> 条件判断：资料足够？
       -> 否：Loop 回 Retrieval（最多 N 轮）
       -> 是：继续
  -> Parallel Reading（RAG 精读多篇文档）
  -> Fusion Agent
  -> Writing Agent
  -> Validation Agent
  -> 条件判断：引用完整？
       -> 否：回到 Retrieval / Writing
       -> 是：COMPLETED
```

### 8.3 编排框架选型（已确定）

本项目采用两层编排，职责不同：

| 层次 | 框架/方式 | 职责 |
| --- | --- | --- |
| Agent 内部编排 | **Spring AI Alibaba Agent Framework 1.1.2.0**（Graph API + Supervisor / Routing） | 定义 Agent 节点、条件边、并行分支、循环补检、上下文 State |
| 任务级编排 | Orchestrator 轻量状态机 + RabbitMQ 事件驱动 | 任务创建、状态推进、消息分发、失败重试、进度事件 |

选择理由：

- Spring AI Alibaba Graph 与本项目使用的 Spring Boot / Spring AI / DashScope 技术栈原生一致。
- Supervisor / Routing / Parallel / Loop 正好覆盖多 Agent 调研场景。
- 任务状态机相对简单，首期不引入 Spring StateMachine、Camunda、Flowable 或 Temporal，避免增加学习与运维成本。
- 若后续需要可视化流程画布、持久化工作流或人工审批节点，再评估 Camunda / Flowable / Temporal。

一句话：**Agent 怎么协作交给 Spring AI Alibaba Graph；任务怎么推进交给 Orchestrator + RabbitMQ。**

## 9. RAG 与工具设计

### 9.1 RAG 与项目的关系

本项目**包含 RAG，但不等同于 RAG**。传统 RAG 通常是“固定知识库 + 用户提问 + 检索片段 + 生成答案”；本项目的 RAG 是其中一个“精读工具”：资料是任务过程中动态获取的，知识库按专题临时构建，且上游有评估 Agent、下游有融合与校验 Agent。

### 9.2 入库链路

```text
PDF/网页文本
  -> 文本清洗
  -> 分块（保留页码/URL锚点）
  -> Embedding
  -> 写入 document_chunk
  -> 建立索引
```

### 9.3 检索链路

```text
查询问题/关键词
  -> 向量化
  -> 相似片段召回
  -> 元数据过滤（时间、来源、专题）
  -> 重排序（可选）
  -> 上下文拼装
  -> 交给 Agent
```

### 9.4 工具清单（补充后）

| 工具 | 作用 | 优先级 | 说明 |
| --- | --- | --- | --- |
| 权威库检索工具 | 知网/万方等平台检索 | P0 | 使用用户自有 API Key |
| OpenAlex 工具 | 开放学术图谱检索 | P0 | 免费，覆盖广 |
| Crossref 工具 | DOI 元数据查询 | P0 | 免费，适合 DOI 补全 |
| Semantic Scholar 工具 | 论文元数据与引用关系 | P0 | 免费额度 |
| arXiv 工具 | 预印本检索 | P1 | 适合技术预研 |
| PubMed 工具 | 生物医学文献 | P1 | 免费 |
| CORE / BASE / DOAJ 工具 | 开放获取文献 | P1 | 免费 |
| Unpaywall 工具 | 查找开放全文链接 | P1 | 免费 |
| 网页搜索工具 | 公开网页资料 | P0 | 见第 23 节推荐 |
| SearXNG 工具 | 自建元搜索 | P1 | 可控、免商业 API |
| PDF 解析工具 | 本地 PDF 文本提取 | P0 | Apache PDFBox 兜底 |
| MCP 工具网关 | 通过 MCP 统一接入 PDF 解析、网页搜索、数据库查询等外部工具 | P1 | 不限于 PDF，具体工具按需注册 |
| 向量检索工具 | 召回相关文档片段 | P0 | PGVector |
| 重排序工具 | 提升片段排序质量 | P1 | 可选 |
| 文本清洗工具 | 去除噪声文本 | P0 | 规则 + 模型 |
| 引用格式化工具 | 统一参考文献格式 | P1 | GB/T 7714、APA 等 |
| 导出工具 | 按用户指定格式生成单个文件，默认 PDF | P0 | 异步导出任务，可选 MD/TXT/DOCX/PDF |

### 9.5 证据模型详解

**证据模型**是一套把“报告中的一句话”绑定到“原始资料中的一个片段”的数据结构。可以把它理解成**机器可读的脚注系统**，但比普通脚注更强：它不仅记录“来自哪篇文章”，还记录“来自哪一页哪一段、原文是什么、相关性多少、被哪个 Agent 使用”。

字段示例：

| 字段 | 含义 |
| --- | --- |
| `evidenceId` | 证据唯一 ID，如 `E-001` |
| `taskId` / `reportId` | 所属任务与报告 |
| `statement` | 报告中引用该证据的表述 |
| `sourceMaterialId` | 来源资料 ID |
| `documentChunkId` | 来源片段 ID |
| `quote` | 原文摘录 |
| `pageNo` / `url锚点` | 页码或网页定位 |
| `score` | 相关性与可信度评分 |
| `usedByAgent` | 使用该证据的 Agent |
| `verificationStatus` | 校验状态：未校验/通过/存疑 |

示例：

> 报告表述：“RAG 能显著降低长文档问答中的事实偏差 [E-001]。”
>
> `E-001` 指向：资料 ID `M-102`，PDF 第 5 页第 3 段，原文摘录“……实验显示引用准确率提升……”，相关性 0.91。

解决的问题：

- 防止模型虚构引用。
- 用户点击结论即可查看原文依据。
- 报告更新时知道哪些结论需要重新校验。
- 出现争议时可按证据强弱排序。

## 10. 技术栈

### 10.1 总体技术栈表

| 层级 | 技术/组件 | 版本或说明 | 状态 |
| --- | --- | --- | --- |
| 前端 | Vue 3 + Element Plus | 管理台、专题与报告页面 | 已确定 |
| 前端构建 | Vite | 前端工程化 | 建议 |
| 网关 | Spring Cloud Gateway | 随 Spring Cloud `2025.0.0` | 已确定 |
| 后端基础 | Spring Boot | `3.5.6` | 已确定 |
| 构建 | Maven 多模块 | 父 POM + 子模块 | 已确定 |
| 语言 | Java | JDK 17+ | 已确定 |
| 样板代码 | Lombok | 由 Spring Boot BOM 管理 | 已确定 |
| 参数校验 | Spring Boot Validation | 请求 DTO 校验 | 已确定 |
| 接口文档 | SpringDoc OpenAPI | `springdoc-openapi-starter-webmvc-ui:2.10.1` | 已确定 |
| 可观测基础 | Spring Boot Actuator | 健康检查与指标 | 已确定 |
| AI 基础 | Spring AI | `1.1.2` | 已确定 |
| Agent 编排框架 | Spring AI Alibaba Agent Framework | `1.1.2.0`，Graph + Supervisor / Routing | 已确定 |
| 任务级编排 | Orchestrator 轻量状态机 + RabbitMQ | 状态推进与事件驱动 | 已确定 |
| 模型接入 | Spring AI Alibaba DashScope Starter | Extensions `1.1.2.1` | 已确定 |
| 模型服务 | 阿里云百炼 DashScope | 唯一确定的大模型供应商 | 已确定 |
| 文档解析 | Apache PDFBox | 本地兜底 PDF 解析 | 已确定 |
| MCP 接入 | Spring AI Alibaba MCP Starter | 统一接入各类外部 MCP 工具 | 建议 |
| 微服务 | Spring Cloud | `2025.0.0` | 已确定 |
| 微服务治理 | Spring Cloud Alibaba | `2025.0.0.0` | 已确定 |
| 注册发现 | Nacos Discovery | 服务注册与发现 | 已确定 |
| 配置中心 | Nacos Config | 集中配置与动态刷新 | 已确定 |
| 限流熔断 | Sentinel | 含 Gateway 适配 | 已确定 |
| 服务调用 | OpenFeign + LoadBalancer | 服务间同步调用 | 已确定 |
| 消息队列 | RabbitMQ | 异步任务与事件解耦 | 已确定 |
| 业务库 | PostgreSQL | 专题、任务、资料、日志、报告 | 已确定 |
| 向量库 | PostgreSQL + PGVector | 文档向量与相似检索 | 已确定 |
| 缓存 | Redis | 缓存、任务状态、幂等键 | 已确定 |
| 对象存储 | MinIO | PDF 原件与导出文件 | 已确定 |
| 导出 | Apache POI + Playwright/LibreOffice | 按用户指定格式生成单个文件，默认 PDF | 已确定 |
| 日志 | SLF4J + Logback | 结构化 JSON 日志 | 建议 |
| 指标链路 | Micrometer + Prometheus + Grafana | 指标与告警 | 建议 |
| 链路追踪 | OpenTelemetry / SkyWalking | 跨服务追踪 | 建议 |
| 容器化 | Docker + Docker Compose | 本地与云服务器部署 | 已确定 |
| 生产编排 | Kubernetes | 后续演进可选 | 待定 |

### 10.2 版本兼容依据

- Spring Boot `3.5.6` 与 Spring Cloud `2025.0.x` 匹配。
- Spring Cloud Alibaba `2025.0.0.0` 适配 Spring Boot `3.5.x` 与 Spring Cloud `2025.0.x`。
- Spring AI Alibaba `1.1.2.0` 对齐 Spring AI `1.1.2`，支持 Agent Skills 与多 Agent 模式。
- 官方更高补丁 `1.1.2.2` 对齐 Boot `3.5.8`；因本项目指定 Boot `3.5.6`，基线采用 `1.1.2.0`。
- SpringDoc OpenAPI v2 面向 Spring Boot 3.x，基线使用 `2.10.1`。

### 10.3 技术选型理由

- **Spring AI Alibaba**：与 Spring Boot 生态一致，原生支持 DashScope、Graph、多 Agent 模式。
- **Spring Cloud Alibaba**：Nacos + Sentinel 覆盖注册、配置、限流熔断。
- **RabbitMQ**：比 Redis Stream 更适合可靠异步任务、死信队列与延迟消息。
- **PostgreSQL + PGVector**：业务数据与向量数据同库，降低运维复杂度。
- **MinIO**：自托管对象存储，适合云服务器部署。
- **SpringDoc OpenAPI**：Controller 注解生成接口文档，便于调试与前后端协作。

## 11. 模块与代码结构

### 11.1 后端 Maven 模块（建议）

```text
deep-research-backend/
├── pom.xml
├── common/
├── gateway/
├── orchestrator/
├── agent-worker/
├── tool-service/
├── data-service/
└── export-service/
```

所有模块继承父 POM，统一依赖版本、编码、Java 版本与构建插件。

### 11.2 包结构约定

```text
com.deepresearch.<module>
├── config/        配置类
├── controller/    REST 接口
├── service/       业务逻辑
├── agent/         Agent 定义与编排（agent-worker）
├── tool/          外部工具封装（tool-service）
├── client/        Feign 客户端
├── domain/        领域实体
├── dto/           请求/响应对象
├── repository/    数据访问
├── messaging/     RabbitMQ 生产者与消费者
├── exception/     异常处理
└── util/          工具类
```

### 11.3 前端模块（建议）

```text
web/
├── src/api/       接口封装
├── src/views/     页面：专题、任务、资料、报告、日志、凭据管理
├── src/components/ 通用组件
├── src/stores/    状态管理
└── src/router/    路由
```

## 12. 数据模型

### 12.1 数据表与向量表

在 PostgreSQL + PGVector 方案下，**没有独立的 NoSQL 向量数据库**。所谓“向量表”就是 PostgreSQL 中带有 `vector` 类型列的表。因此：

- **普通业务数据表**：`research_topic`、`research_task`、`research_plan`、`source_material`、`agent_node_record`、`tool_call_log`、`evidence_ref`、`research_report`、`report_snapshot`、`user_account`、`user_credential`、`export_task`、`audit_log`、`workflow_template`、`source_provider`、`task_event`。
- **向量表**：`document_chunk`（含 `embedding vector(dim)` 列）。

### 12.2 核心表与字段说明

| 表 | 关键字段 | 字段含义 |
| --- | --- | --- |
| `research_topic` | `id` | 专题唯一 ID |
|  | `name` | 专题名称 |
|  | `topic` | 调研主题描述 |
|  | `time_range` | 资料时间范围 |
|  | `preferences` | 资料类型、来源偏好 |
|  | `exclude_keywords` | 排除关键词 |
|  | `owner_id` | 所属用户，用于隔离 |
|  | `status` | 正常/删除 |
| `research_task` | `id` | 任务唯一 ID |
|  | `topic_id` | 所属专题 |
|  | `status` | 状态机状态 |
|  | `current_node` | 当前 Agent 节点 |
|  | `retry_count` | 已重试次数 |
|  | `started_at` / `finished_at` | 起止时间 |
|  | `error_message` | 失败原因 |
| `research_plan` | `id` | 计划 ID |
|  | `task_id` | 所属任务 |
|  | `plan_json` | 规划 Agent 输出的结构化计划 |
|  | `version` | 计划版本，支持重规划 |
| `source_material` | `id` | 资料 ID |
|  | `topic_id` | 所属专题 |
|  | `title` / `url` / `doi` | 标题、链接、DOI |
|  | `source_type` | 权威库/开放源/网页/PDF |
|  | `provider` | 具体来源，如 CNKI、OpenAlex |
|  | `published_at` | 发布时间 |
|  | `quality_score` / `relevance_score` | 质量与相关性评分 |
| `document_chunk` | `id` | 分片 ID |
|  | `material_id` | 所属资料 |
|  | `chunk_index` | 分片序号 |
|  | `content` | 文本内容 |
|  | `embedding` | 向量列（PGVector） |
|  | `page_no` | 页码 |
|  | `token_count` | Token 数，用于成本控制 |
| `agent_node_record` | `id` | 节点记录 ID |
|  | `task_id` | 所属任务 |
|  | `agent_type` | Agent 类型 |
|  | `input_summary` / `output_summary` | 输入输出摘要 |
|  | `status` | 成功/失败/重试 |
|  | `duration_ms` | 耗时 |
|  | `token_usage` | Token 消耗 |
| `tool_call_log` | `id` | 调用日志 ID |
|  | `task_id` | 所属任务 |
|  | `tool_name` | 工具名 |
|  | `request_params` | 请求参数（脱敏） |
|  | `response_summary` | 响应摘要 |
|  | `status` / `duration_ms` | 状态与耗时 |
| `evidence_ref` | `id` | 证据 ID |
|  | `task_id` / `report_id` | 所属任务与报告 |
|  | `material_id` / `chunk_id` | 指向来源资料与片段 |
|  | `statement` | 报告中的表述 |
|  | `quote` | 原文摘录 |
|  | `score` | 证据强度 |
| `research_report` | `id` | 报告 ID |
|  | `task_id` / `topic_id` | 所属任务与专题 |
|  | `content_md` | Markdown 正文 |
|  | `version` | 报告版本 |
|  | `status` | 草稿/完成 |
| `report_snapshot` | `id` | 快照 ID |
|  | `report_id` | 所属报告 |
|  | `content_md` | 快照内容 |
| `user_account` | `id` | 用户 ID |
|  | `username` | 登录名 |
|  | `role` | 角色：USER/ADMIN |
|  | `status` | 启用/禁用 |
| `user_credential` | `id` | 凭据 ID |
|  | `user_id` | 所属用户 |
|  | `provider` | 平台，如 CNKI、Wanfang |
|  | `secret_cipher` | 加密后的 API Key |
|  | `status` | 有效/失效 |
| `export_task` | `id` | 导出任务 ID |
|  | `report_id` | 所属报告 |
|  | `format` | 用户指定格式：MD/TXT/DOCX/PDF；未指定时默认 PDF |
|  | `status` | 排队/生成中/成功/失败 |
|  | `file_url` | MinIO 文件地址 |
| `audit_log` | `id` | 审计 ID |
|  | `user_id` | 操作用户 |
|  | `action` | 登录/删除/导出等 |
|  | `resource_id` | 操作对象 |
|  | `created_at` | 操作时间 |
| `workflow_template` | `id` | 模板 ID |
|  | `name` | 模板名称 |
|  | `graph_json` | Agent 节点与边配置 |
| `source_provider` | `id` | 数据源 ID |
|  | `code` | 如 OPENALEX、CNKI、TAVILY |
|  | `config_json` | 地址、限额等配置 |
| `task_event` | `id` | 事件 ID |
|  | `task_id` | 所属任务 |
|  | `event_type` | 状态变更/节点完成 |
|  | `payload` | 事件内容 |

### 12.3 索引建议

- `research_task(topic_id, status)`
- `source_material(topic_id, source_type)`
- `source_material(doi)`、`source_material(url)`
- `document_chunk(material_id, chunk_index)`
- `agent_node_record(task_id, agent_type)`
- `tool_call_log(task_id, tool_name)`
- `evidence_ref(report_id, material_id)`
- `user_credential(user_id, provider)` 唯一索引
- PGVector 向量索引按规模选择 HNSW / IVFFlat

### 12.4 数据保留

- 用户删除专题时默认软删除。
- 报告快照保留最近 N 个版本。
- 用户 API Key 加密存储，日志中只记录脱敏尾号。
- 导出文件在 MinIO 中按策略归档或清理。

## 13. 接口文档


- `d:/ScholarReviewAgent/API.md`

后端 Controller 需引入 SpringDoc OpenAPI 注解，便于接口调试与前后端协作：

- `springdoc-openapi-starter-webmvc-ui:2.10.1`（MVC 服务）
- `springdoc-openapi-starter-webflux-ui:2.10.1`（Gateway/WebFlux 服务）
- 常用注解：`@Tag`、`@Operation`、`@Parameter`、`@RequestBody`、`@ApiResponse`、`@Schema`、`@SecurityRequirement`
- Swagger UI：`/swagger-ui/index.html`
- OpenAPI JSON：`/v3/api-docs`

## 14. 安全与合规

### 14.1 认证与授权

- 用户通过 JWT 登录，网关统一校验 Token。
- 所有业务表必须带 `owner_id` 或可追溯到 `owner_id`。
- 普通用户只能访问自己的专题、任务、资料、报告与凭据。
- 角色：`USER`、`ADMIN`；后续可扩展 `REVIEWER`。
- 管理接口与审计日志接口仅管理员可访问。

### 14.2 密钥与敏感数据

- 用户自有 API Key 属于敏感数据，必须加密存储。
- 日志中禁止打印完整密钥、Token、用户上传文件内容。
- 凭据使用前校验归属用户，禁止跨用户复用。
- 生产环境密钥管理优先使用配置中心或云密钥管理服务。

### 14.3 数据合规

- 用户自带 Key 接入知网/万方时，需遵守平台服务条款与调用频率限制。
- 项目不内置、不共享账号，不绕过付费墙。
- 用户上传资料仅用于其本人专题。
- 报告输出需标注“仅供参考，重要结论请人工核验”。

### 14.4 审计

审计日志记录：登录、专题创建/删除、任务发起/取消、报告导出、凭据变更、权限变更、配置变更。

## 15. 非功能需求

| 类别 | 要求 |
| --- | --- |
| 性能 | 检索与评分尽量并行；向量检索需建索引；单节点超时可配置 |
| 可扩展性 | Agent 节点可插拔；工具可替换；服务可横向扩容 |
| 并发 | RabbitMQ 削峰；服务无状态；数据库与缓存连接池可控；幂等键防重复提交 |
| 可靠性 | 节点失败可重试；外部工具失败可降级；任务状态可恢复 |
| 一致性 | 任务状态以编排服务为准；数据服务提供幂等写入接口 |
| 可观测性 | 日志、指标、链路追踪、Agent Token 统计齐全 |
| 可维护性 | 模块边界清晰；配置与代码分离；核心逻辑有测试 |
| 兼容性 | 后端 Java 17+；前端现代浏览器；API 版本化 |
| 成本可控 | 模型调用需统计 Token；补检轮次有上限；长文档先筛后读 |

## 16. 配置与环境变量

| 变量 | 用途 | 示例 |
| --- | --- | --- |
| `NACOS_SERVER_ADDR` | Nacos 地址 | `127.0.0.1:8848` |
| `NACOS_NAMESPACE` | Nacos 命名空间 | `dev` |
| `SENTINEL_DASHBOARD` | Sentinel 控制台 | `127.0.0.1:8858` |
| `DASHSCOPE_API_KEY` | 百炼/DashScope 密钥 | 由环境注入 |
| `DASHSCOPE_MODEL` | 默认对话模型 | `qwen-plus` |
| `DASHSCOPE_EMBEDDING_MODEL` | 默认向量模型 | `text-embedding-v3` |
| `DB_URL` | PostgreSQL 连接串 | `jdbc:postgresql://127.0.0.1:5432/deep_research` |
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号 | 由环境注入 |
| `REDIS_HOST` / `REDIS_PORT` | Redis 地址 | `127.0.0.1:6379` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | RabbitMQ 地址 | `127.0.0.1:5672` |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | RabbitMQ 账号 | 由环境注入 |
| `MINIO_ENDPOINT` | MinIO 地址 | `http://127.0.0.1:9000` |
| `MINIO_BUCKET` | 存储桶 | `deep-research` |
| `MCP_SERVER_URLS` | 多个 MCP 工具服务地址，逗号分隔 | `http://mcp-pdf:3000,http://mcp-search:3001` |
| `ACADEMIC_API_BASE_URL` | 开放学术接口地址 | 由环境注入 |
| `WEB_SEARCH_PROVIDER` | 网页搜索提供方 | `TAVILY` / `SEARXNG` |
| `MAX_RETRIEVAL_ROUNDS` | 最大补检轮次 | `2` |
| `MAX_AGENT_TIMEOUT_MS` | 单 Agent 超时 | `120000` |

## 17. 部署与运维

### 17.1 部署形态

已确定采用**云服务器部署**。第一阶段使用 Docker Compose 在单台云服务器上编排所有中间件与后端服务；第二阶段视负载演进到 Kubernetes。

### 17.2 本地开发前置条件

- JDK 17+
- Maven 3.8+
- Node.js 18+
- Docker / Docker Compose
- PostgreSQL 14+（建议启用 PGVector）
- Redis 7+
- RabbitMQ 3.12+
- MinIO
- Nacos 3.x
- Sentinel Dashboard

### 17.3 启动顺序

1. 启动 PostgreSQL、Redis、RabbitMQ、MinIO、Nacos、Sentinel Dashboard。
2. 初始化数据库表结构与 PGVector 扩展。
3. 启动 `data-service`。
4. 启动 `tool-service`、`agent-worker`、`export-service`。
5. 启动 `orchestrator`。
6. 启动 `gateway`。
7. 启动前端。

### 17.4 环境划分

| 环境 | 用途 | 配置来源 |
| --- | --- | --- |
| `dev` | 本地开发 | 本地配置 + 可选 Nacos |
| `test` | 集成测试 | 独立数据库与中间件 |
| `prod` | 云服务器生产 | 配置中心 + 密钥管理 + HTTPS |

### 17.5 云服务器关注点

- 域名与 HTTPS 证书。
- 网关限流与 IP 黑名单。
- 数据库定时备份与恢复演练。
- MinIO 数据持久化与容量告警。
- Prometheus + Grafana 监控与告警。
- 日志集中收集与保留周期。
- 用户 API Key 加密与备份安全。

## 18. 测试与验收

### 18.1 测试策略

| 层级 | 内容 |
| --- | --- |
| 单元测试 | 去重规则、评分规则、状态机、DTO 转换 |
| 集成测试 | Feign 调用、Nacos 注册、RabbitMQ 消息、数据库与 Redis |
| 接口测试 | REST API 参数、权限、错误码、分页、Swagger 文档 |
| 端到端测试 | 创建专题 → 发起任务 → 生成报告 → 导出 |
| AI 效果测试 | 固定题集评估引用有效率、幻觉率、报告结构完整度 |
| 并发测试 | 多用户同时发起任务、幂等、资源隔离 |
| 故障测试 | 模型超时、工具限流、数据库不可用、RabbitMQ 宕机 |

### 18.2 AI 效果评估指标

| 指标 | 说明 |
| --- | --- |
| Citation Precision | 报告中引用是否指向真实相关来源 |
| Citation Recall | 关键结论是否都有来源支撑 |
| Hallucination Rate | 无证据支撑表述的比例 |
| Dedup Accuracy | 重复资料识别准确率 |
| Plan Feasibility | 规划 Agent 输出计划的可执行比例 |
| Report Completeness | 报告结构是否覆盖模板要求 |

### 18.3 首版验收清单

- [ ] 用户可登录且资源按用户隔离
- [ ] 可创建、查询、删除调研专题
- [ ] 可配置用户自有学术 API Key
- [ ] 可通过 MCP 工具网关或本地解析处理 PDF 并入库
- [ ] 可发起异步调研任务并查看状态
- [ ] 可完成多 Agent 主线流程并生成报告
- [ ] 报告包含来源索引与证据引用
- [ ] 节点日志与工具日志可查询
- [ ] 支持按用户指定格式导出 MD/TXT/DOCX/PDF，未指定时默认 PDF
- [ ] RabbitMQ 异步任务可正常工作
- [ ] 各服务可通过 Nacos 注册发现
- [ ] Sentinel 规则可生效
- [ ] Swagger 接口文档可访问
- [ ] Docker Compose 可一键启动

## 19. 实施路线

| 阶段 | 目标 | 关键交付 |
| --- | --- | --- |
| M0 基座 | 工程与基础设施可运行 | Maven 多模块、网关、Nacos、Sentinel、RabbitMQ、基础配置 |
| M1 用户与数据 | 多用户与资料可落库 | JWT、用户隔离、数据服务、表结构、凭据加密 |
| M2 检索与 RAG | 资料可召回、可精读 | 权威库/免费源、网页搜索、MCP 工具网关、PDF 解析、分块、向量化 |
| M3 多 Agent 主线 | 端到端产出报告 | Spring AI Alibaba Graph 编排、状态机、证据模型、报告生成与校验 |
| M4 导出与体验 | 可演示、可交付 | 前端页面、按用户指定格式导出（默认 PDF）、MinIO、接口文档、日志看板 |
| M5 生产化 | 云服务器稳定运行 | Docker Compose、监控告警、备份、限流、审计 |
| M6 进阶 | 提升质量与智能度 | 迭代补检、流程模板、投票裁决、可视化流程 |

## 20. 风险与应对

| 风险 | 影响 | 应对 |
| --- | --- | --- |
| 模型幻觉与引用虚构 | 报告可信度下降 | 强制证据引用、校验 Agent、人工复核提示 |
| 用户 Key 失效或滥用 | 检索失败 | 状态检测、降级免费源、脱敏日志 |
| 外部 API 限速或变更 | 检索不稳定 | 多源降级、适配器层、重试 |
| 长链任务耗时过长 | 用户体验差 | 异步任务、进度反馈、并行节点、超时控制 |
| Token 成本失控 | 成本不可预测 | 先筛后读、上下文压缩、补检轮次上限 |
| 文档解析质量差 | RAG 效果下降 | 分块策略可配置、OCR 后续扩展、失败资料隔离 |
| 多 Agent 结果冲突 | 报告自相矛盾 | 显式呈现分歧、证据强弱标记、投票机制 |
| 多用户隔离失效 | 严重安全风险 | 所有查询强制 `owner_id`、接口测试覆盖越权场景 |
| 数据隐私泄露 | 合规风险 | 密钥加密、日志脱敏、删除策略、审计 |
| 版本兼容问题 | 构建或运行失败 | 锁定 BOM 版本，升级前跑全量回归 |

## 21. 术语表

| 术语 | 说明 |
| --- | --- |
| Agent | 具备特定职责、可调用工具并完成子任务的智能体 |
| Multi-Agent | 多个 Agent 按编排规则协同完成复杂任务 |
| Supervisor | 负责统筹调度子 Agent 的控制者角色 |
| Routing | 根据任务类型选择不同执行分支的模式 |
| Graph | Spring AI Alibaba 中用于编排节点与边的流程模型 |
| RAG | Retrieval-Augmented Generation，检索增强生成 |
| Chunk | 文档分块后的文本片段 |
| Embedding | 文本的向量表示 |
| Evidence Ref | 报告结论与原始资料片段的绑定关系 |
| Nacos | 服务注册发现与配置中心 |
| Sentinel | 限流、熔断与防护组件 |
| OpenFeign | 声明式 HTTP 服务调用客户端 |
| RabbitMQ | 消息队列，用于异步任务与事件解耦 |
| PGVector | PostgreSQL 的向量扩展 |
| MCP | Model Context Protocol，模型上下文协议 |
| OCR | Optical Character Recognition，光学字符识别 |

## 22. 架构决策记录

### ADR-001：按能力边界拆微服务，而非按 Agent 数量拆服务

- 决策：Agent 协作放在 `agent-worker` 内，用 Spring AI Alibaba 编排；工具、导出与数据独立成服务。
- 理由：避免服务数量爆炸，降低跨服务调用延迟，同时保留扩容与故障隔离边界。

### ADR-002：业务库与向量库统一使用 PostgreSQL + PGVector

- 决策：首期使用 PostgreSQL 存储业务数据与向量。
- 理由：运维简单，事务与关联查询方便；后续数据量大时可迁移专用向量库。

### ADR-003：使用 Nacos 承担注册发现与配置中心

- 决策：所有微服务接入 Nacos Discovery 与 Nacos Config。
- 理由：与 Spring Cloud Alibaba 体系一致，支持配置动态刷新与环境隔离。

### ADR-004：支持用户自带 Key 接入权威学术平台

- 决策：支持知网/万方等平台 API，但 Key 必须由用户提供并加密存储。
- 理由：权威文献主要沉淀在这些平台；项目不内置账号、不绕过付费墙，降低合规风险。

### ADR-005：Spring Boot 3.5.6 下的 AI 版本基线

- 决策：使用 Spring AI `1.1.2` + Spring AI Alibaba `1.1.2.0`。
- 理由：对齐用户指定的 Boot `3.5.6`；更高 SAA 补丁对齐 Boot `3.5.8`，升级需回归验证。

### ADR-006：使用 RabbitMQ 承载异步任务

- 决策：用 RabbitMQ 替代 RocketMQ/Redis Stream 作为任务队列。
- 理由：可靠投递、死信队列、延迟消息与管理界面成熟，适合调研任务场景。

### ADR-007：通过 MCP 工具网关统一接入外部工具

- 决策：通过 MCP 协议统一接入 PDF 解析、网页搜索、数据库查询等外部工具，不限于 PDF；关键工具提供本地兜底实现。
- 理由：统一工具调用协议，降低新增工具的接入成本，保留可替换性。

### ADR-008：云服务器 Docker Compose 优先

- 决策：生产先采用单台云服务器 + Docker Compose，后续再评估 Kubernetes。
- 理由：降低初期运维复杂度，快速验证业务价值。

### ADR-009：Agent 编排使用 Spring AI Alibaba Graph，任务编排使用轻量状态机 + RabbitMQ

- 决策：Agent 协作使用 Spring AI Alibaba Agent Framework `1.1.2.0` 的 Graph / Supervisor / Routing；任务状态流转由 Orchestrator 轻量状态机与 RabbitMQ 事件驱动完成。
- 理由：与现有 Spring AI / DashScope 技术栈一致，覆盖多 Agent 场景，同时避免引入 Camunda、Flowable、Temporal 或 Spring StateMachine 带来的额外复杂度。

## 23. 待确认问题与项目决策

| 原问题 | 用户决策 | 文档处理 |
| --- | --- | --- |
| 部署形态 | 云服务器部署 | 已写入第 17 章，Docker Compose 优先 |
| 并发任务数 | 暂未知，但真实代码需考虑并发 | 已写入第 15 章，RabbitMQ + 无状态 + 幂等 |
| 多用户隔离 | 线上必须做到 | 已提升为 P0，写入第 14 章 |
| 大模型供应商 | 阿里云百炼 DashScope | 已确定为唯一基线 |
| 学术检索 | 用户自有 Key + 免费源 | 已写入第 9.4 节 |
| 网页搜索 | 免费 Search API / 自建元搜索 | 见下方推荐 |
| 外部工具 | 通过 MCP 协议统一接入，不限于 PDF | 已写入 ADR-007 |
| 导出格式 | 用户指定格式，未指定默认 PDF | 已写入第 5、10、12 章与 `API.md` |
| Agent 编排框架 | Spring AI Alibaba Graph / Supervisor / Routing | 已写入第 8.3 节与 ADR-009 |
| OCR / MCP 概念 | 需要先解释 | 已写入第 25 章 |
| 消息队列 | 引入 RabbitMQ | 已写入 ADR-006 |

### 23.1 免费学术检索源推荐

| 数据源 | 特点 | 适用场景 |
| --- | --- | --- |
| OpenAlex | 免费、覆盖广、API 友好 | 学术图谱与文献元数据 |
| Crossref | DOI 注册机构元数据 | DOI 查询与引用补全 |
| Semantic Scholar | 论文元数据、引用关系 | 技术趋势与引用网络 |
| arXiv | 预印本 | AI/CS 技术预研 |
| PubMed | 生物医学 | 医学与生命科学 |
| CORE | 开放获取论文 | 全文开放资源 |
| BASE | 开放获取搜索引擎 | 综合学术检索 |
| DOAJ | 开放获取期刊目录 | 期刊文章 |
| Unpaywall | 查找开放全文链接 | 获取合法开放版本 |

建议组合：**OpenAlex + Crossref + Semantic Scholar 作为默认免费底座，arXiv/PubMed 按领域启用，Unpaywall 补充开放全文。**

### 23.2 免费网页搜索推荐

| 工具 | 特点 | 建议 |
| --- | --- | --- |
| Tavily Search API | 面向 AI 应用，免费额度 | 首选商业免费额度方案 |
| Brave Search API | 免费额度较友好 | 备选 |
| SearXNG | 自建元搜索引擎 | 云服务器长期最可控 |
| DuckDuckGo | 无官方稳定免费 API | 可作为 SearXNG 后端来源 |
| Wikipedia / Wikidata API | 免费、稳定 | 背景知识补充 |
| Serper / Google 搜索 API | 有免费试用额度 | 成本可控时使用 |

建议组合：**SearXNG 自建为主，Tavily 作为免费额度补充，避免长期依赖单一商业 API。**

### 23.3 OCR 与 MCP 概念说明

- **OCR（光学字符识别）**：把扫描版 PDF 或图片中的文字识别成可编辑文本。普通 PDF 解析只能提取已有文本层，扫描版 PDF 没有文本层，需要 OCR。
- **MCP（Model Context Protocol）**：一种让大模型/Agent 调用外部工具的标准协议。可以把 MCP 服务理解为“工具服务器”，Agent 通过统一协议调用 PDF 解析、网页搜索、数据库查询等能力。

## 24. 维护约定

- 本文档是项目主说明文档，功能、架构或技术栈变更时需同步更新。
- 接口细节不在本文维护，统一在 `API.md`。
- “已确定”内容的变更需记录原因与影响范围。
- 每个里程碑结束后检查第 23 章的决策项与第 20 章的风险表。
- 代码中不提交真实密钥、个人数据或受版权保护资料。
- 重要架构调整应追加 ADR 编号，而不是直接覆盖历史决策。

## 25. 名词解释与学习地图

### 25.1 概念解释

| 名词 | 通俗解释 | 在项目中的作用 |
| --- | --- | --- |
| Gateway | 系统统一入口 | 路由、鉴权、限流、日志 |
| OpenFeign | 像调用本地方法一样调用远程 HTTP 接口 | Orchestrator 调用各服务 |
| Sentinel | 流量防护组件 | 限流、熔断、降级 |
| MinIO | 自建对象存储 | 存 PDF 原件与导出文件 |
| Micrometer | 指标采集门面 | 埋点统计 |
| Prometheus | 指标存储与查询 | 拉取并保存指标 |
| Grafana | 指标可视化面板 | 看监控与告警 |
| OpenTelemetry | 链路追踪标准 | 记录一次请求跨服务经过哪些节点 |
| SkyWalking | APM 链路追踪系统 | 同类方案，可视化调用链 |
| Docker | 应用打包成镜像 | 保证环境一致 |
| Docker Compose | 一条命令启动多个容器 | 本地/云服务器编排中间件 |
| Kubernetes | 容器编排平台 | 大规模生产部署 |
| RabbitMQ | 消息队列 | 异步任务、削峰、死信 |
| SpringDoc / OpenAPI | 自动生成接口文档 | Controller 注解生成 Swagger |
| MCP | 工具调用协议 | 统一接入 PDF 解析、搜索、数据库等各类外部工具 |
| OCR | 图片转文字 | 处理扫描版 PDF |

### 25.2 项目驱动学习顺序

1. **Docker + Docker Compose**：先把 PostgreSQL、Redis、RabbitMQ、MinIO、Nacos 跑起来。
2. **Gateway + OpenFeign**：实现网关路由和服务间调用。
3. **Sentinel**：给网关和 Feign 调用加限流规则。
4. **SpringDoc OpenAPI**：给 Controller 加注解，打开 Swagger 调试。
5. **RabbitMQ**：把任务创建改成消息驱动。
6. **MinIO**：上传 PDF，生成预签名下载链接。
7. **Micrometer + Prometheus + Grafana**：暴露 Actuator 指标并做面板。
8. **OpenTelemetry / SkyWalking**：追踪一次调研任务跨服务的完整链路。
9. **Kubernetes**：在云服务器稳定后，再学习生产级编排。

## 26. 问题答疑与变更记录

| 编号 | 用户问题 | 结论 |
| --- | --- | --- |
| 1 | 与知网/万方检索的差异 | 本项目是调研助理，不是数据库检索；数据库只是数据源之一 |
| 2 | 是否类似 RAG | 包含 RAG 作为精读模块，但项目不等于 RAG |
| 3 | 是否支持用户 Key 与多格式导出 | 支持，已写入第 1.4、5.3、10、12 章 |
| 4 | 每个 Agent 是否拆成微服务 | 当前不拆，Agent 作为 `agent-worker` 内组件 |
| 5 | 状态机每个状态含义 | 已在第 6.1 节逐项说明 |
| 6 | 职责拆分与 Agent 拆分区别 | 采用职责拆分，Agent 拆分作为未来可选项 |
| 7 | 编排模式细节 | 已在第 8.2 节系统解释 Sequential/Parallel/Routing/Supervisor/Loop |
| 8 | 工具清单是否补充 | 已补充权威库、免费源、SearXNG、MCP、导出工具 |
| 9 | 证据模型是什么 | 已在第 9.5 节解释：结论到原文片段的可追溯绑定 |
| 10 | 微服务组件如何学习 | 已在第 25 章给出学习地图 |
| 11 | 数据表/向量表与字段解释 | 已在第 12 章区分并解释字段，补充多张表 |
| 12 | API 文档单独抽取 | 已创建 `API.md`，本文第 13 章只保留入口 |
| 13 | 从输入到输出谁在干活 | 已在第 4.1、6.1、8.2 节串起完整链路，见 `API.md` 交互示例 |
| 14 | 待确认问题决策 | 已在第 23 章记录用户决策与推荐方案 |
| 15 | MCP 是否只用于 PDF | 否，MCP 作为通用工具网关，可接入 PDF、搜索、数据库等 |
| 16 | 导出是否一次生成多个格式 | 否，支持多格式但由用户指定一个格式，未指定默认 PDF |
| 17 | 编排使用什么框架 | Agent 编排用 Spring AI Alibaba Graph；任务编排用轻量状态机 + RabbitMQ |
