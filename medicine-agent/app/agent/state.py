from typing import Literal

from pydantic import BaseModel, Field

from app.models.drug import DrugSearchRecord

# 结构化输出
class AgentState(BaseModel):
    intent: Literal[
        "DRUG_SEARCH",
        "OTC_CONSULTATION",
        "DRUG_DETAIL",
        "SPECIFICATION_COMPARE",
        "ORDER_OR_CART_HELP",
        "OUT_OF_SCOPE",
    ] = "OUT_OF_SCOPE"

    symptom_terms: list[str] = Field(default_factory=list)
    requested_drug_names: list[str] = Field(default_factory=list)

    duration_text: str | None = None
    age_group: str | None = None

    special_populations: list[str] = Field(default_factory=list)
    allergy_statements: list[str] = Field(default_factory=list)
    current_medication_statements: list[str] = Field(
        default_factory=list
    )

    red_flags: list[str] = Field(default_factory=list)
    missing_questions: list[str] = Field(default_factory=list)

    risk_level: Literal[
        "SELF_CARE",
        "CAUTION",
        "HIGH",
        "EMERGENCY",
    ] = "CAUTION"

    candidates: list[DrugSearchRecord] = Field(
        default_factory=list
    )
