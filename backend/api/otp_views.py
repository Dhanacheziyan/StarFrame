import secrets
from datetime import timedelta

from django.conf import settings
from django.contrib.auth.models import User
from django.core.mail import send_mail
from django.utils import timezone
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.tokens import RefreshToken

from .models import PasswordResetOTP


class SendPasswordOtpView(APIView):
    """Generate a 6-digit OTP and send it to the user's real email inbox via SMTP."""
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        email = str(request.data.get("email", "")).strip().lower()
        if not email or "@" not in email:
            return Response({"detail": "Enter a valid email address."}, status=status.HTTP_400_BAD_REQUEST)

        # Invalidate previous unused OTPs for this email
        PasswordResetOTP.objects.filter(email=email, is_used=False).update(is_used=True)

        otp_code = f"{secrets.randbelow(900000) + 100000}"
        PasswordResetOTP.objects.create(email=email, otp_code=otp_code)

        subject = "StarFrame Login & Password Reset OTP"
        message = (
            f"Your StarFrame 6-digit verification code is: {otp_code}\n\n"
            f"This code expires in 5 minutes.\n"
            f"If you did not request this, please ignore this email.\n\n"
            f"— StarFrame Team"
        )
        sender = getattr(settings, "DEFAULT_FROM_EMAIL", None) or getattr(settings, "EMAIL_HOST_USER", "supportstarframe@gmail.com")

        try:
            send_mail(subject, message, sender, [email], fail_silently=False)
        except Exception as exc:
            return Response(
                {"detail": f"Could not send OTP email. Check EMAIL_HOST_USER & EMAIL_HOST_PASSWORD in backend/.env ({exc})"},
                status=status.HTTP_503_SERVICE_UNAVAILABLE,
            )

        return Response({"message": f"6-digit OTP sent to {email}."})


class VerifyPasswordOtpView(APIView):
    """Verify 6-digit OTP, optionally reset password, and return JWT tokens for instant login."""
    permission_classes = [permissions.AllowAny]

    def post(self, request):
        email = str(request.data.get("email", "")).strip().lower()
        otp_code = str(request.data.get("otp", "")).strip()
        new_password = str(request.data.get("new_password", ""))

        if not email or len(otp_code) != 6:
            return Response({"detail": "Enter email and 6-digit OTP."}, status=status.HTTP_400_BAD_REQUEST)

        record = (
            PasswordResetOTP.objects.filter(email=email, otp_code=otp_code, is_used=False)
            .order_by("-created_at")
            .first()
        )
        if not record:
            return Response({"detail": "Invalid OTP code."}, status=status.HTTP_400_BAD_REQUEST)

        if timezone.now() - record.created_at > timedelta(minutes=5):
            record.is_used = True
            record.save()
            return Response({"detail": "OTP expired. Request a new code."}, status=status.HTTP_400_BAD_REQUEST)

        record.is_used = True
        record.save()

        user = User.objects.filter(email__iexact=email).first()
        if not user:
            username = email.split("@")[0]
            user = User.objects.create_user(username=username, email=email)
        if len(new_password) >= 6:
            user.set_password(new_password)
            user.save()

        refresh = RefreshToken.for_user(user)
        return Response({
            "message": "OTP verified successfully!",
            "access": str(refresh.access_token),
            "refresh": str(refresh),
            "email": user.email,
            "username": user.username,
        })
