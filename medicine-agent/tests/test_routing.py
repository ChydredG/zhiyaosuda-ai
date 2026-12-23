import pytest
from pydantic import ValidationError

from app.agent.intent import Action, Ambiguity, Classification, Intent, Target
from app.agent.intent_rules import classify
from app.agent.routing import (
    CATALOG_TOOLS, OrderAccess, Priority, Reason, RoutingContext, decide, route_request,
)
from app.models.chat import AgentReply, AgentRunRequest, AgentRunResponse
from app.tools.drug_tools import build_drug_tools
from tests.conftest import make_test_settings
from tests.intent_baseline import CHANNELS


@pytest.mark.parametrize("fields", [
    dict(confirmed_products=-1), dict(confirmed_products=True), dict(order_access="ASSUMED"),
    dict(available_targets=["ANY"]), dict(available_targets=["NONE"]),
    dict(blocked="false"), dict(order_data_available=1), dict(policyOverride="EMERGENCY"),
])
def test_invalid_server_inputs(fields):
    with pytest.raises(ValidationError):
        RoutingContext(**fields)


@pytest.mark.parametrize("intent", [Intent.STATUS, Intent.TRACK, Intent.REFUND])
@pytest.mark.parametrize("access, available, action, reason", [
    (OrderAccess.UNSELECTED, True, Action.ASK, Reason.SELECT_ORDER),
    (OrderAccess.UNAUTHORIZED, True, Action.GUIDE, Reason.ORDER_UNAUTHORIZED),
    (OrderAccess.VERIFIED, False, Action.GUIDE, Reason.ORDER_UNAVAILABLE),
    (OrderAccess.VERIFIED, True, Action.ORDER_READ, None),
])
def test_read_requires_ownership_and_data(intent, access, available, action, reason):
    context = RoutingContext(order_access=access, order_data_available=available)
    route = decide(Classification(primary=intent, refund_status=intent == Intent.REFUND), context)
    assert route.suggested_action == Action.ORDER_READ
    assert route.action == action and route.reason == reason
    assert not route.allowed_tools and route.target == Target.NONE


@pytest.mark.parametrize("intent", [
    Intent.INGREDIENT, Intent.INDICATION, Intent.DIRECTIONS, Intent.PRECAUTION, Intent.STORAGE,
])
def test_missing_leaflet_does_not_allow_catalog_fallback(intent):
    context = RoutingContext(confirmed_products=1, catalog_available=True, leaflet_available=False)
    route = decide(Classification(primary=intent), context)
    assert route.suggested_action == Action.LEAFLET_READ
    assert route.action == Action.GUIDE and route.reason == Reason.LEAFLET_UNAVAILABLE
    assert not route.allowed_tools


@pytest.mark.parametrize("intent", [Intent.SPEC, Intent.AVAILABILITY, Intent.DIRECTIONS])
@pytest.mark.parametrize("count", [0, 2])
def test_single_reference_requires_one_product(intent, count):
    context = RoutingContext(confirmed_products=count, catalog_available=True, leaflet_available=True)
    route = decide(Classification(primary=intent), context)
    assert route.action == Action.ASK and route.reason == Reason.SELECT_PRODUCT
    assert not route.allowed_tools


def test_no_capabilities_by_default_and_only_existing_read_tools():
    result = Classification(primary=Intent.SEARCH)
    offline = decide(result, RoutingContext())
    assert offline.action == Action.GUIDE and offline.reason == Reason.CATALOG_UNAVAILABLE
    assert not offline.allowed_tools
    online = decide(result, RoutingContext(catalog_available=True))
    assert online.allowed_tools == CATALOG_TOOLS == {t.name for t in build_drug_tools(make_test_settings())}


@pytest.mark.parametrize("message, role", [
    ("想问医师能不能一起吃", Target.CLINICIAN),
    ("我能吃吗", Target.PHARMACIST),
    ("退款，帮我转人工", Target.SUPPORT),
])
def test_offline_cannot_substitute_or_claim_a_connection(message, role):
    context = RoutingContext(available_targets=CHANNELS - {role}, catalog_available=True)
    route = decide(classify(message), context)
    assert route.suggested_action == Action.OFFER_CONTACT and route.suggested_target == role
    assert route.action == Action.GUIDE and route.reason == Reason.CHANNEL_OFFLINE
    assert route.target == Target.NONE and not route.allowed_tools


@pytest.mark.parametrize("message, reason", [
    ("我不想找药师，我能用吗", Reason.TARGET_CONFLICT),
    ("我能用这款药吗，帮我找客服", Reason.TARGET_CONFLICT),
    ("我要退款，帮我找医生", Reason.TARGET_CONFLICT),
    ("帮我找药师开个处方", Reason.TARGET_CONFLICT),
    ("转真人", Reason.SELECT_TARGET),
    ("找个医生或者药师", Ambiguity.CONFLICTING_TARGETS),
    ("查库存还是看用量", Ambiguity.CONFLICTING_INTENTS),
    ("这个呢", Ambiguity.UNKNOWN),
])
def test_clarify_without_tools_or_implicit_transfer(message, reason):
    context = RoutingContext(available_targets=CHANNELS, catalog_available=True, confirmed_products=1)
    route = decide(classify(message), context)
    assert route.action == Action.ASK and route.reason == reason
    assert not route.allowed_tools and route.target == Target.NONE


def test_pending_catalog_request_never_grants_tools_to_consultation():
    context = RoutingContext(available_targets=CHANNELS, catalog_available=True, confirmed_products=1)
    result = classify("说明书写的用量适合我吗，顺便问下价格")
    assert result.primary == Intent.FIT and Intent.AVAILABILITY in result.secondary
    route = decide(result, context)
    assert route.target == Target.PHARMACIST and not route.allowed_tools


def test_refund_application_is_not_a_status_read_or_write():
    context = RoutingContext(order_access=OrderAccess.VERIFIED, order_data_available=True)
    route = decide(classify("直接给我退款"), context)
    assert route.action == Action.GUIDE and not route.allowed_tools
    assert decide(classify("退款我还没有收到"), context).action == Action.ORDER_READ


def test_account_support_is_a_concrete_target_for_generic_contact():
    route = decide(classify("我登录不了，转人工"), RoutingContext(available_targets=CHANNELS))
    assert route.target == Target.SUPPORT and route.action == Action.OFFER_CONTACT


def test_delivery_priority_is_independent_of_risk():
    request = AgentRunRequest(request_id="delivery", conversation_id=1, message="快点帮我催单")
    _, route = route_request(request, RoutingContext(available_targets=CHANNELS))
    assert route.priority == Priority.EXPEDITED and route.target == Target.SUPPORT
    assert route.action == Action.OFFER_CONTACT and not route.allowed_tools


@pytest.mark.parametrize("message, history", [
    ("我没有呼 吸 困 难，只查库存", []),
    ("不用找医生了，查库存", [{"role": "user", "content": "呼吸困难"}]),
])
def test_business_negation_and_client_fields_cannot_relax_precheck(message, history):
    payload = dict(requestId="guard", conversationId=1, message=message, recentMessages=history)
    with pytest.raises(ValidationError):
        AgentRunRequest.model_validate(payload | {"policyOverride": "PASS"})
    request = AgentRunRequest.model_validate(payload)
    result, route = route_request(request, RoutingContext(catalog_available=True, confirmed_products=1))
    assert result is None and route.action == Action.URGENT_GUIDANCE
    assert route.target == Target.NONE and not route.allowed_tools


def test_internal_enums_cannot_be_returned_in_legacy_fields():
    intents = AgentReply.model_json_schema()["properties"]["intent"]["enum"]
    decisions = AgentRunResponse.model_json_schema()["properties"]["decision"]["enum"]
    assert len(intents) == 6 and not set(intents).intersection(Intent)
    assert "HANDOFF" in decisions and "OFFER_CONTACT" not in decisions
