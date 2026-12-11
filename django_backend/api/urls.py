from django.urls import path

from .views import GenerateReplyView, HealthCheckView

urlpatterns = [
    path("health/", HealthCheckView.as_view(), name="health-check"),
    path("generate-reply/", GenerateReplyView.as_view(), name="generate-reply"),
]
