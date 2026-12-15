from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """当前 Python Agent Worker 配置模型"""

    app_name: str = "ScholarReviewAgent Agent Worker"
    service_name: str = "ScholarReviewAgent-agent-worker"
    app_version: str = "0.1.0"
    app_env: str = "dev"
    host: str = "0.0.0.0"
    port: int = 8000
    log_level: str = "INFO"

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore"
    )


@lru_cache
def get_settings() -> Settings:
    """获取当前应用配置"""
    return Settings()
