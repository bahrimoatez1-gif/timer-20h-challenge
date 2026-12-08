from sqlalchemy import BigInteger, Column, ForeignKey, String
from database import Base


class ChallengeModel(Base):
    __tablename__ = "challenges"

    id = Column(String, primary_key=True, index=True)
    title = Column(String, nullable=False)
    category = Column(String, nullable=False, default="Skill Mastery")
    target_duration_ms = Column(BigInteger, nullable=False, default=72_000_000)
    accumulated_elapsed_ms = Column(BigInteger, nullable=False, default=0)
    status = Column(String, nullable=False, default="IDLE")
    active_session_start_ms = Column(BigInteger, nullable=True)
    created_at_ms = Column(BigInteger, nullable=False)
    updated_at_ms = Column(BigInteger, nullable=False)


class SessionLogModel(Base):
    __tablename__ = "session_logs"

    id = Column(String, primary_key=True, index=True)
    challenge_id = Column(String, ForeignKey("challenges.id", ondelete="CASCADE"), nullable=False, index=True)
    start_time_ms = Column(BigInteger, nullable=False)
    end_time_ms = Column(BigInteger, nullable=False)
    duration_ms = Column(BigInteger, nullable=False)
    note = Column(String, nullable=False, default="")
    updated_at_ms = Column(BigInteger, nullable=False)
