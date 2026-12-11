import logging
import re
from typing import Any, Dict, List, Optional

import httpx
from django.conf import settings

from .prompts import MASTER_SYSTEM_PROMPT, build_user_prompt

logger = logging.getLogger(__name__)

EMOJI_PATTERN = re.compile(
    "[\U0001F300-\U0001FAFF\U00002600-\U000027BF\U0001F000-\U0001F2FF]+",
    flags=re.UNICODE,
)


class AgnesClientError(Exception):
    def __init__(self, message: str, status_code: int = 502, code: str = "agnes_error"):
        super().__init__(message)
        self.message = message
        self.status_code = status_code
        self.code = code


class AgnesClient:
    def __init__(
        self,
        api_key: Optional[str] = None,
        base_url: Optional[str] = None,
        default_model: Optional[str] = None,
        timeout_seconds: Optional[float] = None,
    ):
        self.api_key = (api_key if api_key is not None else settings.AGNES_API_KEY).strip()
        self.base_url = (base_url if base_url is not None else settings.AGNES_BASE_URL).rstrip("/")
        self.default_model = (default_model if default_model is not None else settings.AGNES_MODEL_ID).strip()
        self.timeout_seconds = timeout_seconds if timeout_seconds is not None else settings.AGNES_TIMEOUT_SECONDS

    def _headers(self) -> Dict[str, str]:
        if not self.api_key:
            raise AgnesClientError(
                "AGNES_API_KEY is not configured on the Django server.",
                status_code=500,
                code="missing_api_key",
            )
        return {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
            "Accept": "application/json",
        }

    def _map_http_error(self, response: httpx.Response) -> AgnesClientError:
        status = response.status_code
        detail = ""
        try:
            payload = response.json()
            if isinstance(payload, dict):
                err = payload.get("error")
                if isinstance(err, dict):
                    detail = str(err.get("message", "")).strip()
                elif payload.get("detail"):
                    detail = str(payload.get("detail")).strip()
        except Exception:
            detail = response.text[:200].strip()

        if status == 401:
            return AgnesClientError(
                detail or "Agnes AI rejected the API key (401 Unauthorized).",
                status_code=401,
                code="invalid_api_key",
            )
        if status == 403:
            return AgnesClientError(
                detail or "Agnes AI access forbidden for this key or model (403 Forbidden).",
                status_code=403,
                code="forbidden",
            )
        if status == 429:
            return AgnesClientError(
                detail or "Agnes AI rate limit reached (429). Please wait a moment and try again.",
                status_code=429,
                code="rate_limited",
            )
        if 500 <= status < 600:
            return AgnesClientError(
                detail or f"Agnes AI upstream server error ({status}). Please retry shortly.",
                status_code=502,
                code="upstream_server_error",
            )
        return AgnesClientError(
            detail or f"Unexpected Agnes AI response status ({status}).",
            status_code=502,
            code="unexpected_status",
        )

    def verify_model_availability(self, model_id: Optional[str] = None) -> Dict[str, Any]:
        target_model = (model_id or self.default_model).strip()
        url = f"{self.base_url}/models"
        try:
            with httpx.Client(timeout=self.timeout_seconds) as client:
                response = client.get(url, headers=self._headers())
        except httpx.TimeoutException:
            raise AgnesClientError("Timed out connecting to Agnes AI models endpoint.", 504, "timeout")
        except httpx.RequestError as exc:
            raise AgnesClientError(f"Network error contacting Agnes AI: {exc}", 502, "connection_error")

        if response.status_code >= 400:
            raise self._map_http_error(response)

        try:
            data = response.json()
        except ValueError:
            raise AgnesClientError("Invalid JSON received from Agnes AI /models.", 502, "invalid_json")

        available_ids: List[str] = []
        raw_models = data.get("data", []) if isinstance(data, dict) else []
        if isinstance(raw_models, list):
            for item in raw_models:
                if isinstance(item, dict) and item.get("id"):
                    available_ids.append(str(item["id"]))

        return {
            "model_id": target_model,
            "available": (target_model in available_ids) if available_ids else True,
            "available_models": available_ids,
        }

    def generate_reply(
        self,
        conversation_text: str,
        context_text: str = "",
        language: str = "AUTO",
        mode: str = "NORMAL",
        situation: str = "",
        model_id: Optional[str] = None,
    ) -> Dict[str, str]:
        selected_model = (model_id or self.default_model).strip() or "agnes-3.0-flash"
        user_prompt = build_user_prompt(
            conversation_text=conversation_text,
            context_text=context_text,
            language=language,
            mode=mode,
            situation=situation,
        )

        payload = {
            "model": selected_model,
            "n": 1,
            "temperature": 0.75,
            "max_tokens": 180,
            "messages": [
                {"role": "system", "content": MASTER_SYSTEM_PROMPT},
                {"role": "user", "content": user_prompt},
            ],
        }

        url = f"{self.base_url}/chat/completions"
        try:
            with httpx.Client(timeout=self.timeout_seconds) as client:
                response = client.post(url, headers=self._headers(), json=payload)
        except httpx.TimeoutException:
            raise AgnesClientError("Agnes AI request timed out. Please try again.", 504, "timeout")
        except httpx.RequestError as exc:
            logger.warning("Agnes AI connection error: %s", exc)
            raise AgnesClientError("Could not reach Agnes AI API. Check network connectivity.", 502, "connection_error")

        if response.status_code >= 400:
            raise self._map_http_error(response)

        try:
            data = response.json()
        except ValueError:
            raise AgnesClientError("Malformed JSON returned by Agnes AI.", 502, "invalid_json")

        choices = data.get("choices") if isinstance(data, dict) else None
        if not isinstance(choices, list) or not choices:
            raise AgnesClientError("Agnes AI returned no reply choices.", 502, "empty_choices")

        message = choices[0].get("message", {}) if isinstance(choices[0], dict) else {}
        content = str(message.get("content", "")).strip()
        if not content:
            raise AgnesClientError("Agnes AI returned an empty reply.", 502, "empty_reply")

        cleaned_reply = self._normalize_single_reply(content)
        return {
            "reply": cleaned_reply,
            "model": str(data.get("model") or selected_model),
        }

    @staticmethod
    def _normalize_single_reply(raw: str) -> str:
        text = raw.strip().strip('"').strip("'")
        lines = [line.strip() for line in text.splitlines() if line.strip()]
        if len(lines) > 1:
            # Keep only the first substantive reply line if the model emitted multiple lines
            first = re.sub(r"^(Option\s*\d+|Reply\s*\d+|[-*\d.)]+)\s*", "", lines[0], flags=re.IGNORECASE).strip()
            text = first if first else lines[0]
        if not EMOJI_PATTERN.search(text):
            text = f"{text} 😊"
        return text
