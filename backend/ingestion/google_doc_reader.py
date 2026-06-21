"""
Reads a Google Doc and returns its plain-text content.

Two auth modes:
1. Public export URL (no auth required for publicly shared docs) — default.
2. Service account via Google Docs API (for private docs) — set
   GOOGLE_SERVICE_ACCOUNT_JSON to the path of a service account JSON file
   (or the JSON string itself).

The Google Doc ID for BoonScroll content:
  1YsIRlyj-qw1DnJWzx_v__TyUx5WnNq_oPXb9Tu7TX8k
"""

import json
import os

import httpx

EXPORT_URL = "https://docs.google.com/document/d/{doc_id}/export?format=txt"


async def read_google_doc_public(doc_id: str) -> str:
    """
    Export the Google Doc as plain text using the public export URL.
    Works for documents shared as 'Anyone with the link can view'.
    """
    url = EXPORT_URL.format(doc_id=doc_id)
    async with httpx.AsyncClient(follow_redirects=True, timeout=30) as client:
        response = await client.get(url)
        response.raise_for_status()
        return response.text


def _build_service_account_credentials(sa_json: str):
    """
    Build Google OAuth2 credentials from a service account JSON file path
    or inline JSON string.
    """
    from google.oauth2 import service_account

    SCOPES = ["https://www.googleapis.com/auth/documents.readonly"]

    # Detect whether sa_json is a file path or raw JSON
    if sa_json.strip().startswith("{"):
        info = json.loads(sa_json)
        return service_account.Credentials.from_service_account_info(info, scopes=SCOPES)
    else:
        return service_account.Credentials.from_service_account_file(sa_json, scopes=SCOPES)


def read_google_doc_service_account(doc_id: str, sa_json: str) -> str:
    """
    Read the Google Doc via the Docs API using service account credentials.
    Returns the concatenated plain text of all paragraph elements.
    """
    from googleapiclient.discovery import build

    creds = _build_service_account_credentials(sa_json)
    service = build("docs", "v1", credentials=creds)
    doc = service.documents().get(documentId=doc_id).execute()

    lines = []
    for element in doc.get("body", {}).get("content", []):
        paragraph = element.get("paragraph")
        if not paragraph:
            continue
        for elem in paragraph.get("elements", []):
            text_run = elem.get("textRun")
            if text_run:
                lines.append(text_run.get("content", ""))

    return "".join(lines)


async def read_google_doc(doc_id: str, sa_json: str = "") -> str:
    """
    Unified entry point. Uses service account if GOOGLE_SERVICE_ACCOUNT_JSON
    is set; otherwise falls back to public export URL.
    """
    effective_sa = sa_json or os.environ.get("GOOGLE_SERVICE_ACCOUNT_JSON", "")
    if effective_sa.strip():
        # Service account path is synchronous (Google client library)
        return read_google_doc_service_account(doc_id, effective_sa)
    return await read_google_doc_public(doc_id)
