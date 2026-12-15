from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.api.health import router as health_router
from app.config import get_settings

settings = get_settings()


@asynccontextmanager
async def lifespan(_: FastAPI) -> AsyncIterator[None]:
    """当前应用生命周期入口"""
    yield


app = FastAPI(
    title=settings.app_name,
    version=settings.app_version,
    description="Python Agent Worker base service",
    lifespan=lifespan
)

app.include_router(health_router)
