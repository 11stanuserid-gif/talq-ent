# Talqent — Feature Map (Hinglish)

**Kis commit ka:** branch `talqent-net2-ui`, commit `6ec3123` (wahi jo zip me hai, versionCode 181 / 0.5.0-net25).
**Kaise banaya:** sab kuch code se nikala hai — Android files `app/src/bond/coinivo/chat/` se, aur server routes `server/worker.js` se. Maine app ki har file me jo `/api/...` route likhe hain, unko server ke route list se match kiya: **app ka har route server par maujood hai, ek bhi toota reference nahi mila**. Ye map "code me kya likha hai" batata hai, "phone par test karke dekha" nahi — jahan test nahi kiya wahan status code ke hisaab se hai.

## Status ka matlab

| Nishan | Matlab |
| --- | --- |
| ✅ | Poora: app ka UI + server ka route dono hain, aur app us route ko sach me call karta hai |
| 🟡 | Aadha: kuch hissa hai, kuch nahi (detail line me likha hai) |
| 🔵 | Sirf server: route bana hua hai par app me usko call karne wala koi screen nahi |
| ⛔ | Shell: screen dikhti hai par peeche koi server kaam nahi, ya sirf phone ki setting hai |

---

## 1. Chat aur messages

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| 1-on-1 chat | Message bhejna, receive karna, history | `ChatActivity.java` | `/api/send`, `/api/thread`, `/api/chats` | ✅ |
| Group chat | Group banana, add/remove, role, approve | `NewGroupActivity.java`, `ChatActivity.java`, `ProfileViewActivity.java` | `/api/chat/add`, `/api/group/remove`, `/api/group/role`, `/api/chat/approve` | ✅ |
| Channels | Broadcast channel, join, stats, admin log | `DiscoverActivity.java`, `JoinRequestsActivity.java`, `ChannelStatsActivity.java`, `AdminLogActivity.java` | `/api/discover`, `/api/join`, `/api/join-requests`, `/api/join-requests/decide`, `/api/chat/adminlog` | ✅ |
| Reply / forward | Kisi message ka reply, aage forward | `ChatActivity.java` | `/api/send` (replyTo, fwd fields), `/api/messages/forward` | ✅ |
| Edit / delete | Message edit, single delete, bulk delete | `ChatActivity.java` | `/api/message/edit`, `/api/message/delete`, `/api/messages/delete-bulk` | ✅ |
| Reactions | Emoji reaction, kaun-kaun react kiya | `ChatActivity.java` | `/api/message/react`, `/api/message/reactors` | ✅ |
| Star / bookmark | Message star karna, starred list | `StarredActivity.java` | `/api/message/star`, `/api/stars` | ✅ |
| Pin message | Chat me message pin | `ChatActivity.java` | `/api/chat/pinmsg` | ✅ |
| Typing indicator | "typing…" dikhana | — | `/api/chat/typing` | 🔵 |
| Delivered / read status | Message delivered aur read tick | — | `/api/message-status`, `/api/message/delivered`, `/api/message/once-seen` | 🟡 view-once ka seen app bhejta hai; delivered-status ka koi app caller nahi |
| Search messages | Chat/message search | `SearchActivity.java`, `MainActivity.java` | `/api/search` | ✅ |
| Drafts | Adhoora message save | `DraftsActivity.java` | `/api/chat/draft` | ✅ |
| Scheduled message | Message baad me bhejna, cancel karna | `SchedListActivity.java`, `SchedReceiver.java`, `RemindReceiver.java` | `/api/schedule`, `/api/schedule/cancel`, `/api/send` | ✅ |
| Slow mode | Group me slow mode | `ChatActivity.java` | `/api/chat/slow` | ✅ |
| Disappearing messages | Auto-delete timer | `ChatActivity.java` | `/api/chat/disappear` | ✅ |
| Offline outbox | Net na ho to message phone me queue, baad me jata hai | `ChatActivity.java` (`outbox`, `outboxDir`) | `/api/send` (client id se duplicate rok) | ✅ |
| Realtime | Live message aana | `ChatActivity.java` (Ably + `/api/ws`) | `/api/ws`, `/api/wsme`, `/api/ably-token` | ✅ app `/api/ws` aur Ably dono use karta hai |
| Polls | Poll banana, vote karna | `ChatActivity.java` | `/api/poll`, `/api/polls`, `/api/poll/vote` | ✅ |
| Events | Event banana, RSVP | `ChatActivity.java` | `/api/event`, `/api/events`, `/api/event/rsvp` | ✅ |
| Split bill | Bill batna, pay mark | `ChatActivity.java` | `/api/bill`, `/api/bills`, `/api/bill/pay` | ✅ |
| Live location | Location live share | `LiveLocService.java`, `ChatActivity.java` | `/api/message/liveloc` | ✅ |
| Translate | Message translate | `ChatActivity.java` | `/api/translate` | ✅ |

## 2. Calls aur meetings

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| 1-on-1 voice/video call | Call lagana, signal exchange, reject, log | `CallActivity.java`, `CallService.java`, `CallsActivity.java` | `/api/call/signal`, `/api/call/state`, `/api/call/log`, `/api/call/reject` | ✅ (reject route ka app caller nahi mila, baaki sab call hota hai) |
| Group call | Multi-party call, SFU se | `GroupCallActivity.java` | `/api/sfu/call`, `/api/sfu/session`, `/api/sfu/close`, `/api/call/waitlist`, `/api/call/admit` | ✅ |
| Waiting room | Call join karne se pehle admit | `GroupCallActivity.java` | `/api/meeting/waitroom`, `/api/call/waiting` | ✅ |
| Meetings | Meeting schedule karna, peek karna | `MeetingsActivity.java`, `ScheduleMeetingActivity.java` | `/api/meeting/peek`, `/api/chats`, `/api/send` | ✅ |
| Dialpad | Number dial karna | `DialpadActivity.java` | — | ⛔ sirf UI, koi route nahi |
| Call log list | Purani calls ki list | `CallsActivity.java` | `/api/calls` | ✅ |

## 3. Status (stories) aur media

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| Status / stories | Status post, dekhna, viewers list, delete | `StatusViewActivity.java`, `MainActivity.java` | `/api/status`, `/api/statuses`, `/api/status/seen`, `/api/status/viewers`, `/api/status/delete` | ✅ |
| View-once photo | Ek baar dikhne wali photo | `ChatActivity.java` | `/api/send` (once flag), `/api/message/once-seen` | ✅ |
| Attach sheet | Gallery, camera, document, location, contact, video note + MORE grid, chat ke upar bottom sheet | `AttachSheet.java`, `CameraActivity.java`, `CropActivity.java`, `PhotoEditActivity.java`, `VideoNoteActivity.java` | `/api/send` (img / file / vnote) | ✅ sheet aur bhejna chalta hai; **Contact tile** par sirf "not built yet" toast aata hai |
| Photo editor | Crop, filter, blur | `PhotoEditActivity.java`, `CropActivity.java`, `BlurProcessor.java` | — | ✅ phone par local |
| Video note | 60 second tak ka video note | `VideoNoteActivity.java` | `/api/send` (vnote flag) | ✅ |
| Media gallery | Chat ki photos/videos ek jagah | `MediaActivity.java` | `/api/chat` | ✅ |
| Stickers | Sticker bhejna, list lena | `ChatActivity.java` | `/api/stickers/list`, `/api/stickers/get`, `/api/stickers/` | 🟡 bhejna aur list chalta hai; **sticker add/delete** (`/api/stickers/add`, `/api/stickers/delete`) sirf server par hai, app me koi screen nahi |
| Wallpaper | Chat ka wallpaper | `WallpaperActivity.java` | — | ✅ phone par local |
| On this day / Memories | Purane din ki yaadein | `MemoriesActivity.java` | `/api/onthisday` | ✅ |
| Storage usage | Kitni jagah lag rahi hai, clear | `StorageActivity.java` | `/api/storage/usage`, `/api/storage/clear` | 🟡 usage app dikhata hai; `/api/storage/clear` ka app caller nahi |
| Wrapped | Saal ka summary (messages, calls, top chat) | `WrappedActivity.java` | `/api/wrapped` | ✅ |

## 4. Security, privacy, devices

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| Encryption | Message encrypt hoke jate hain, chat keys | `Crypto.java`, `ChatActivity.java` | `/api/chat/keys`, `/api/pubkey`, `/api/chat/rotate`, `/api/rotate-hash` | ✅ (rotate-hash ka app caller nahi) |
| Login / register | Phone + hash login, recover | `IntroActivity.java`, `HashActivity.java`, `MainActivity.java` | `/api/login`, `/api/register`, `/api/recover`, `/api/connect` | 🟡 login chalta hai; `/api/recover` ka app caller nahi |
| Email verify | Email jodna, code verify | `EmailActivity.java` | `/api/email`, `/api/email/verify-code` | ✅ |
| App lock | PIN / pattern lock | `LockActivity.java`, `LockSetupActivity.java` | — | ✅ phone par local |
| Privacy settings | Last seen, profile photo, blocks | `PrivacySettingsActivity.java`, `BlockedActivity.java` | `/api/privacy`, `/api/blocks`, `/api/block` | ✅ |
| Devices | Logged-in devices list, revoke all | `DevicesActivity.java`, `App.java` | `/api/devices`, `/api/devices/revoke-all` | ✅ |
| Report | User/message report | `ChatActivity.java` | `/api/report`, `/api/reports`, `/api/reports/decide` | 🟡 report jata hai; **moderation side** (`/api/reports`, `/api/reports/decide`) sirf server par, app me koi screen nahi |
| Backup | Chat backup screen | `BackupActivity.java` | — | ⛔ shell: sirf prefs me "last backup" aur toggles, asli backup kahin likhta hi nahi |
| QR code / My code | Apna code dikhana | `CodeActivity.java` | — | ✅ local QR render |
| Hidden chats | Chhupaye hue chats | `HiddenActivity.java` | `/api/chats` | ✅ |
| Archived | Archive kiye chats | `ArchivedActivity.java` | `/api/chat/flags`, `/api/chats` | ✅ |

## 5. Notifications, realtime, app-level

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| Push (FCM) | Notification aana, reply se seedha jawab | `TqFcmService.java`, `FcmReg.java`, `NotifReplyReceiver.java` | `/api/push/fcm`, `/api/push/fcm-remove`, `/api/push/key` | ✅ |
| Web push | Browser ke liye push subscription | — | `/api/push/subscribe`, `/api/push/unsubscribe` | 🔵 sirf web/server ke liye |
| Widget | Home screen chat widget | `ChatsWidgetProvider.java`, `WidgetService.java` | — | ✅ phone par local |
| App update check | Naya version check | `MainActivity.java` | `/api/app-version`, `/api/updates` | 🟡 app `/api/app-version` use karta hai; `/api/updates` ka caller nahi |
| Theme / font size | Dark mode, text size | `ThemeActivity.java`, `FontSizeActivity.java` | — | ✅ phone par local |
| Battery help | Background me notification band na ho, iske liye guide | `BatteryHelpActivity.java` | — | ✅ sirf guide screen |
| Accounts / identity switch | Ek phone par doosri identity | `AccountsActivity.java`, `SwitchAccountActivity.java` | — | 🟡 sirf local prefs; server par identity switch ka koi route nahi |

## 6. AI aur agent (bot) accounts

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| Talqent AI screen | "Summarize unread", "draft reply" jaise options | `AiActivity.java`, `ToolsActivity.java` | — | ⛔ **shell**: screen hai, par app ek bhi AI/agent route call nahi karta |
| Agent / bot accounts | Bot account banana, scope, rotate, events | — | `/api/agents/create`, `/api/agents/delete`, `/api/agents/mine`, `/api/agents/rotate`, `/api/agents/scope`, `/api/agents/events`, `/api/agent-types`, `/api/agent-stream` | 🔵 **sirf server**: poora agent API bana hua hai, app me usko use karne wala koi screen nahi |
| AI chat / assistant | — | — | (agent-stream) | 🔵 server par hai, app se juda nahi |

## 7. Connect, discovery, folders

| Feature | Kya karta hai | Android | Server | Status |
| --- | --- | --- | --- | --- |
| Connect by code | Code se doosre user se judna | `ConnectActivity.java` | `/api/connect`, `/api/join`, `/api/chats` | ✅ |
| Nearby | Aas-paas ke users dhoondhna | `NearbyActivity.java` | — | ⛔ shell: screen khud likhti hai "Nearby discovery is off — Waiting on: Bluetooth/local-network discovery in the app" |
| Folders | Chats ko folder me rakhna | `Folders.java` | `/api/folders/get`, `/api/folders/set` | 🟡 app me folders **sirf phone ki prefs** me hain (sync nahi); server ke folder routes ka koi app caller nahi |
| Invite friends | Invite link share | `InviteActivity.java` | — | ✅ local share sheet |
| Presence / online | Online status | — | `/api/presence`, `/api/wsme` | 🟡 `/api/wsme` app use karta hai; `/api/presence` ka caller nahi |
| Media token | Media ke liye token | — | `/api/media-token`, `/api/media-token/rotate` | 🔵 sirf server |

---

## 8. Wo routes jo server par hain par app me koi screen nahi (37)

Ye poore server par bane hue hain, par app inhe call nahi karta. Matlab: backend ready hai, app ka hissa baaki hai.

`/api/ably-token`, `/api/agent-stream`, `/api/agent-types`, `/api/agents/create`, `/api/agents/delete`, `/api/agents/events`, `/api/agents/mine`, `/api/agents/rotate`, `/api/agents/scope`, `/api/call/reject`, `/api/chat/typing`, `/api/folders/get`, `/api/folders/set`, `/api/media-token`, `/api/media-token/rotate`, `/api/message-status`, `/api/message/delivered`, `/api/message/history`, `/api/notify`, `/api/notify/log`, `/api/overview`, `/api/presence`, `/api/push/key`, `/api/push/subscribe`, `/api/push/unsubscribe`, `/api/recover`, `/api/rename`, `/api/reports`, `/api/reports/decide`, `/api/rotate-hash`, `/api/sfu/`, `/api/stickers/`, `/api/stickers/add`, `/api/stickers/delete`, `/api/storage/clear`, `/api/updates`

## 9. Shells — screen hai, kaam nahi

| Screen | Kya dikhta hai | Sach |
| --- | --- | --- |
| `AiActivity.java` / `ToolsActivity.java` | "Talqent AI", "Summarize unread", "draft reply" | Koi AI call nahi jaata. Server par agent API pada hai, app se juda nahi. |
| `BackupActivity.java` | "Chat backup", cadence, toggles, "No backup yet" | Sirf prefs. Asli backup/restore code nahi hai. |
| `NearbyActivity.java` | "Connect nearby" | Khud likhta hai ki discovery abhi bani nahi. |
| `DialpadActivity.java` | Dialpad | Koi call/route nahi. |
| `FrameActivity.java` | Profile frame themes | Choice sirf phone ki prefs me save hoti hai, server par frame ka koi route nahi — doosre users ko frame dikhega nahi. |
| `AttachActivity.java` | Purani "Share to chat" screen | Ab use nahi hoti — net25 me attach bottom sheet (`AttachSheet.java`) ne isko replace kiya. File code me padi hai. |
| Contact tile (attach sheet) | "Contact" | Tap par "Sharing a contact card is not built yet" toast. |
| `PrivacyActivity.java`, `PrivacyTextActivity.java` | Privacy policy text | Sirf text pages. |

## 10. Do zaroori baatein developer ke liye

1. **Server ka code branch me thoda purana hai.** `server/worker.js` jo `talqent-net2-ui` par hai, production wale `main` (commit `3d9ed91`) se chhota sa peeche hai: main me message save fail hone par asli D1 error wapas aata hai (S14-01), branch wale copy me purana generic message hai. Routes dono me same hain (135), isliye app kuch bhi aisa call nahi karta jo production me missing ho. Deploy ke liye main wala worker.js lo.
2. **Keystore zip me nahi hai.** Release keystore aur uska password, identity/crypto files, owner-access file — ye jaan-boojh kar offline rakhe gaye hain. Isliye zip se bana APK naya debug app ban kar install hoga, par published app ka update accept nahi karega.
3. **Test coverage:** maine har feature phone par chala kar nahi dekha. Jo status ✅ hai wo "app us route ko call karta hai aur route server par maujood hai" par based hai; jo 🔵/⛔ hai wo "app me caller hi nahi mila" par. Kisi bhi feature ko ship karne se pehle usko device par ek baar chala kar dekh lena.
