from typing import List, Optional
from pydantic import BaseModel, ConfigDict


class ChallengeSchema(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: str
    title: str
    category: str
    target_duration_ms: int
    accumulated_elapsed_ms: int
    status: str
    active_session_start_ms: Optional[int] = None
    created_at_ms: int
    updated_at_ms: int


class SessionLogSchema(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: str
    challenge_id: str
    start_time_ms: int
    end_time_ms: int
    duration_ms: int
    note: str = ""
    updated_at_ms: int


class SyncBatchRequest(BaseModel):
    challenges: List[ChallengeSchema] = []
    sessions: List[SessionLogSchema] = []


class SyncBatchResponse(BaseModel):
    server_time_ms: int
    challenges: List[ChallengeSchema]
    sessions: List[SessionLogSchema]
