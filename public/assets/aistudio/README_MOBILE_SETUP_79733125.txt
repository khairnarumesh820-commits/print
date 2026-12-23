===========================================================================
  PrintSetu Mobile Admin App v13.0 — Setup & Connect Guide
===========================================================================

WHAT WAS FIXED IN v13.0:
1. License Key Prefix Bug Fixed: Changed "DIRECT_LOGIN|" -> "DIRECT|" so
   new users created from Mobile Admin match PrintSetu v12.9 desktop/.exe!
2. Fresh GET before Payment Approve/Reject & User Edits (prevents credit
   overwrite or double-approval).
3. Wrong Token / Wrong URL Blocked: Login refuses to open dashboard on
   HTTP 401/403 or unreachable server.
4. Direct Key Collision Guard: Warns if same key already exists for a
   different mobile number (give a unique PIN!).
5. Added Minimum Recharge (Rs) control inside Control tab.
6. Added PWA manifest.json + sw.js + icons (installable Android/iPhone App!).

HOW TO MAKE IT A MOBILE APP (FREE — ~2 MINUTES):
1. Extract this ZIP into a folder (keep index.html, manifest.json, sw.js &
   icons together).
2. Upload the folder privately to Netlify Drop (https://app.netlify.com/drop)
   or Cloudflare Pages (https://dash.cloudflare.com -> Workers & Pages ->
   Create -> Pages -> Upload assets).
3. Open the generated https://... link on your phone (Android Chrome or
   iPhone Safari):
   - Android Chrome: Tap "Install" banner OR menu (3 dots) -> "Add to Home
     screen" / "Install app".
   - iPhone Safari: Share button -> "Add to Home Screen".

HOW TO CONNECT:
- Connection Mode: Cloudflare Worker Proxy (Recommended)
- Worker Proxy Base URL: https://YOUR-WORKER.workers.dev
- Admin Token: Your APP_ADMIN_TOKEN from Cloudflare Worker Secrets
  (NEVER paste APP_CLIENT_TOKEN here, and NEVER share this URL with users!)
===========================================================================

GLOBAL ADMIN GMAIL OTP SWITCH (NEW IN THIS BUILD):
- Home tab: 'Global Admin Gmail OTP: ON/OFF' quick button.
- Control tab: 'Global Admin Gmail OTP (All .EXE PCs)' card with optional
  display Gmail label + ON/OFF buttons.
- Syncs via sagar_studio/admin_2fa_policy (NO webhook URL or secret stored
  in Firebase!).
- Before turning ON globally, make sure:
    1) GMAIL_OTP_APPS_SCRIPT.gs is deployed on your Gmail.
    2) CLOUDFLARE_WORKER_PROXY.js v13.0 is deployed with
       GMAIL_OTP_WEBHOOK_URL & GMAIL_OTP_SECRET secrets.
    3) REQUIRE_ADMIN_TOKEN_FOR_OTP is kept "false" (default) so customer
       .exe PCs can request/verify OTP when the global switch is ON.
    4) FIREBASE_RULES.json v13.0 is published (read access on
       admin_2fa_policy).
