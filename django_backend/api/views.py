from django.conf import settings
from rest_framework import status
from rest_framework.response import Response
from rest_framework.views import APIView

from services.agnes_client import AgnesClient, AgnesClientError
from .serializers import GenerateReplySerializer


class HealthCheckView(APIView):
    def get(self, request):
        requested_model = request.query_params.get("model_id", "").strip() or settings.AGNES_MODEL_ID
        client = AgnesClient()
        try:
            model_status = client.verify_model_availability(requested_model)
            return Response(
                {
                    "status": "ok",
                    "provider": "agnes-ai",
                    "model_id": model_status["model_id"],
                    "model_available": model_status["available"],
                    "available_models": model_status["available_models"],
                },
                status=status.HTTP_200_OK,
            )
        except AgnesClientError as exc:
            return Response(
                {
                    "status": "error",
                    "provider": "agnes-ai",
                    "code": exc.code,
                    "detail": exc.message,
                },
                status=exc.status_code,
            )


class GenerateReplyView(APIView):
    def post(self, request):
        serializer = GenerateReplySerializer(data=request.data)
        if not serializer.is_valid():
            return Response(
                {
                    "code": "validation_error",
                    "detail": "Invalid request payload.",
                    "errors": serializer.errors,
                },
                status=status.HTTP_400_BAD_REQUEST,
            )

        data = serializer.validated_data
        client = AgnesClient()
        try:
            result = client.generate_reply(
                conversation_text=data["conversation_text"],
                context_text=data.get("context_text", ""),
                language=data["language"],
                mode=data["mode"],
                situation=data.get("situation", ""),
                model_id=data.get("model_id") or None,
            )
            return Response(
                {
                    "reply": result["reply"],
                    "model": result["model"],
                    "language": data["language"],
                    "mode": data["mode"],
                },
                status=status.HTTP_200_OK,
            )
        except AgnesClientError as exc:
            return Response(
                {
                    "code": exc.code,
                    "detail": exc.message,
                },
                status=exc.status_code,
            )
