from rest_framework import serializers


class GenerateReplySerializer(serializers.Serializer):
    LANGUAGE_CHOICES = ("AUTO", "HINDI", "GUJARATI", "HINGLISH", "GUJGLISH", "ENGLISH")
    MODE_CHOICES = ("NORMAL", "ADULT_18_PLUS")

    conversation_text = serializers.CharField(
        required=True,
        allow_blank=False,
        max_length=4000,
        error_messages={"blank": "Conversation text cannot be empty."},
    )
    context_text = serializers.CharField(
        required=False,
        allow_blank=True,
        default="",
        max_length=4000,
    )
    language = serializers.ChoiceField(choices=LANGUAGE_CHOICES, default="AUTO")
    mode = serializers.ChoiceField(choices=MODE_CHOICES, default="NORMAL")
    adult_confirmed = serializers.BooleanField(default=False)
    situation = serializers.CharField(
        required=False,
        allow_blank=True,
        default="",
        max_length=200,
    )
    model_id = serializers.CharField(
        required=False,
        allow_blank=True,
        default="",
        max_length=120,
    )

    def validate(self, attrs):
        if attrs.get("mode") == "ADULT_18_PLUS" and not attrs.get("adult_confirmed"):
            raise serializers.ValidationError(
                {"adult_confirmed": "18+ mode requires explicit adult age confirmation."}
            )
        return attrs
