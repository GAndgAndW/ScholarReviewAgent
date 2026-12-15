from fastapi import APIRouter, Depends

from app.config import Settings, get_settings

router = APIRouter(tags=["health"])


@router.get("/health")
def health(settings: Settings = Depends(get_settings)) -> dict[str, str]:
    """返回当前服务健康状态"""
    return {
        "status": "UP",
        "service": settings.service_name,
        "env": settings.app_env
    }
