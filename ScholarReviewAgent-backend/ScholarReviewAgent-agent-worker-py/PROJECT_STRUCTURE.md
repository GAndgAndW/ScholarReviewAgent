# Python Agent Worker 项目结构说明


## 当前结构

```text
ScholarReviewAgent-agent-worker-py/
├── pyproject.toml
├── .env.example
├── PROJECT_STRUCTURE.md
└── app/
    ├── __init__.py
    ├── main.py
    ├── config.py
    └── api/
        ├── __init__.py
        └── health.py
```

## 根目录文件

### `pyproject.toml`

当前 Python 项目的元数据与依赖配置文件

作用：

- 声明项目名称、版本和描述
- 声明当前要求的最低 Python 版本
- 声明当前基座运行所需的依赖
- 声明开发阶段可选依赖
- 声明构建后端与包发现规则

当前依赖包括：

- `fastapi`：提供 Web API 能力
- `uvicorn[standard]`：提供 ASGI 服务运行能力
- `pydantic`：提供数据模型与校验能力
- `pydantic-settings`：提供配置读取与校验能力
- `python-dotenv`：支持从 `.env` 文件读取配置

### `.env.example`

当前环境变量模板文件

作用：

- 展示本地运行所需配置项
- 提供默认值示例
- 不保存真实密钥或敏感信息

当前包含：

- `APP_NAME`
- `SERVICE_NAME`
- `APP_VERSION`
- `APP_ENV`
- `HOST`
- `PORT`
- `LOG_LEVEL`

### `PROJECT_STRUCTURE.md`

当前项目结构说明文档

作用：

- 按当前项目层次说明已存在的目录
- 按当前项目层次说明已存在的文件
- 说明每个当前文件的作用
- 后续新增文件后，在此文档对应位置补充

## `app` 目录

### `app/`

当前 Python 应用主目录

作用：

- 存放当前可运行应用代码
- 作为 Python 包被导入
- 承载当前 FastAPI 入口、配置和接口

### `app/__init__.py`

标识 `app` 目录为 Python 包

作用：

- 让 Python 可以导入 `app` 目录下的模块
- 当前不承载业务逻辑

### `app/main.py`

当前 FastAPI 应用入口文件

作用：

- 创建 FastAPI 应用实例
- 设置应用名称、版本和描述
- 注册当前健康检查路由
- 提供应用生命周期入口

当前文件不包含 Agent、LangGraph 或 RabbitMQ 逻辑

### `app/config.py`

当前配置读取文件

作用：

- 定义当前配置模型
- 从环境变量或 `.env` 文件读取配置
- 提供统一的配置访问入口
- 对配置字段进行类型校验

当前配置对应 `.env.example` 中的字段

## `app/api` 目录

### `app/api/`

当前 API 路由目录

作用：

- 存放当前对外暴露的 HTTP 接口
- 当前仅包含健康检查接口

### `app/api/__init__.py`

标识 `api` 目录为 Python 包

作用：

- 让 Python 可以导入 `app.api` 下的模块
- 当前不承载业务逻辑

### `app/api/health.py`

当前健康检查接口文件

作用：

- 提供 `GET /health`
- 返回当前服务状态
- 返回当前服务名
- 返回当前运行环境

该接口用于确认 Python Agent Worker 基座是否已经正常启动
