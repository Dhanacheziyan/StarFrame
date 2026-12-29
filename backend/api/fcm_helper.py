"""
StarFrame Push Notification Helper (FCM + persistent AppNotification).
Always saves an in-app notification row in the database so Android & Web stay
synced even when FCM server credentials are not yet configured.
"""
import logging
import os

import requests
from django.contrib.auth.models import User

from .models import AppNotification, DeviceToken

logger = logging.getLogger(__name__)


def _send_fcm_tokens(tokens, title, body, notif_type):
    if not tokens:
        return
    server_key = os.environ.get("FCM_SERVER_KEY", "").strip()
    if not server_key:
        logger.info("FCM_SERVER_KEY not set; saved in-app notification only.")
        return

    url = "https://fcm.googleapis.com/fcm/send"
    headers = {
        "Authorization": f"key={server_key}",
        "Content-Type": "application/json",
    }
    payload = {
        "registration_ids": list(tokens),
        "notification": {"title": title, "body": body},
        "data": {"type": notif_type, "title": title, "body": body},
        "priority": "high",
    }
    try:
        requests.post(url, json=payload, headers=headers, timeout=6)
    except Exception as exc:
        logger.warning("FCM send failed: %s", exc)


def notify_user(user, notif_type, title, body):
    """Create a persistent AppNotification and send live FCM push if configured."""
    if not user:
        return None
    notif = AppNotification.objects.create(
        user=user,
        notif_type=notif_type,
        title=title,
        body=body,
    )
    tokens = list(DeviceToken.objects.filter(user=user).values_list("token", flat=True))
    _send_fcm_tokens(tokens, title, body, notif_type)
    return notif


def broadcast_audition(project_title, role_needed, city, exclude_user=None):
    """Persist a new-audition alert for active users and push via FCM."""
    title = f"New Audition · {city}"
    body = f"{project_title} is casting for {role_needed}. Apply now on StarFrame."
    qs = User.objects.filter(is_active=True)
    if exclude_user is not None:
        qs = qs.exclude(pk=exclude_user.pk)
    users = list(qs[:200])
    AppNotification.objects.bulk_create([
        AppNotification(user=u, notif_type="audition", title=title, body=body)
        for u in users
    ])
    tokens = list(
        DeviceToken.objects.filter(user__in=users).values_list("token", flat=True)
    )
    _send_fcm_tokens(tokens, title, body, "audition")
