from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    DATABASE_URL: str
    GEMINI_API_KEY: str
    GOOGLE_DOC_ID: str = "1YsIRlyj-qw1DnJWzx_v__TyUx5WnNq_oPXb9Tu7TX8k"
    GOOGLE_SERVICE_ACCOUNT_JSON: str = ""
    FIREBASE_SERVICE_ACCOUNT_JSON: str = ""

    class Config:
        env_file = ".env"


settings = Settings()
