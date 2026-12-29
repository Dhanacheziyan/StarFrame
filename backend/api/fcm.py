"""
Firebase Cloud Messaging (FCM) push notification helper for StarFrame backend.

Setup (once):
1. Download your Firebase service account JSON into backend/ (NEVER commit to Git!).
2. Set FCM_SERVICE_ACCOUNT_PATH in backend/.env.
3. Install firebase-admin: pip install firebase-admin
"""
import os

_initialized = False


def _ensure_initialized():
    global _initialized
    if _initialized:
        return True
    cred_path = os.environ.get("FCM_SERVICE_ACCOUNT_PATH", "")
    if not cred_path or not os.path.exists(cred_path):
        return False
    try:
        import firebase_admin
        from firebase_admin import credentials

        if not firebase_admin._apps:
            cred = credentials.Certificate(cred_path)
            firebase_admin.initialize_app(cred)
        _initialized = True
        return True
    except Exception:
        return False


def send_push_to_token(token: str, title: str, body: str, notif_type: str = "audition") -> bool:
    """Send a push notification to a single Android device token."""
    if not token or not _ensure_initialized():
        return False
    try:
        from firebase_admin import messaging

        msg = messaging.Message(
            notification=messaging.Notification(title=title, body=body),
            data={"type": notif_type, "title": title, "body": body},
            token=token,
        )
        messaging.send(msg)
        return True
    except Exception:
        return False


def broadcast_audition_alert(topic: str, title: str, body: str) -> bool:
    """Broadcast a live audition notification to all users subscribed to the topic (e.g. 'all_auditions')."""
    if not _ensure_initialized():
        return False
    try:
        from firebase_admin import messaging

        msg = messaging.Message(
            notification=messaging.Notification(title=title, body=body),
            data={"type": "audition", "title": title, "body": body},
            topic=topic,
        )
        messaging.send(msg)
        return True
    except Exception:
        return False
