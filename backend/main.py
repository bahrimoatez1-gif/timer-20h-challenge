import time
from typing import List
from fastapi import Depends, FastAPI
from sqlalchemy.orm import Session

import models
import schemas
from database import Base, engine, get_db

Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="20-Hour Challenge Offline-First Sync API",
    version="1.0.0",
)


@app.get("/api/v1/health")
def health_check():
    return {"status": "ok", "server_time_ms": int(time.time() * 1000)}


@app.get("/api/v1/challenges", response_model=List[schemas.ChallengeSchema])
def list_challenges(db: Session = Depends(get_db)):
    return (
        db.query(models.ChallengeModel)
        .order_by(models.ChallengeModel.updated_at_ms.desc())
        .all()
    )


@app.post("/api/v1/sync", response_model=schemas.SyncBatchResponse)
def sync_batch(payload: schemas.SyncBatchRequest, db: Session = Depends(get_db)):
    # Idempotent last-write-wins merge for offline-first clients
    for incoming in payload.challenges:
        existing = db.get(models.ChallengeModel, incoming.id)
        if existing is None:
            db.add(models.ChallengeModel(**incoming.model_dump()))
        elif incoming.updated_at_ms >= existing.updated_at_ms:
            for key, value in incoming.model_dump().items():
                setattr(existing, key, value)

    for incoming_session in payload.sessions:
        existing_session = db.get(models.SessionLogModel, incoming_session.id)
        if existing_session is None:
            db.add(models.SessionLogModel(**incoming_session.model_dump()))
        elif incoming_session.updated_at_ms >= existing_session.updated_at_ms:
            for key, value in incoming_session.model_dump().items():
                setattr(existing_session, key, value)

    db.commit()

    all_challenges = db.query(models.ChallengeModel).all()
    all_sessions = db.query(models.SessionLogModel).all()

    return schemas.SyncBatchResponse(
        server_time_ms=int(time.time() * 1000),
        challenges=all_challenges,
        sessions=all_sessions,
    )
