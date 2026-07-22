# Feature Upgrade Design

Date: 2026-05-15 | Status: Approved

## Overview

Add JWT auth, user roles (regular/reviewer), comment system, image detail page, AI auto-tagging (Qwen3.6-flash), and image review workflow to the Pinterest-clone image sharing app. Implemented in 4 modules, full-stack per module.

---

## Module 1: JWT Auth + Roles + Chinese Messages

### Database Changes

```sql
ALTER TABLE user ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER';
ALTER TABLE user ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';

CREATE TABLE reviewer_invite (
    code VARCHAR(32) PRIMARY KEY,
    used_by BIGINT UNSIGNED NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

Roles: `USER`, `REVIEWER`. Status: `ACTIVE`, `BANNED`.

### JWT Flow

```
Register/Login → backend returns { token, user }
Frontend stores token in localStorage
Axios request interceptor adds Authorization: Bearer <token>
Backend JWT filter parses token, injects user context
```

JWT payload: `{ userId, username, role, exp }`. 7-day expiry. Library: `io.jsonwebtoken` (jjwt).

### Role Registration

- Registration form adds role selector (User / Reviewer)
- Reviewer requires invitation code (from `reviewer_invite` table), one-time use
- Backend validates: code exists, not yet used

### Frontend Changes

| File | Change |
|------|--------|
| `LoginView.vue` | Add role selector + invitation code field for reviewer |
| `services/api.js` | Axios interceptor for Authorization header; 401 redirect |
| `App.vue` | Read user via JWT decode or /api/users/me endpoint |
| `PrimaryNav.vue` | Show "Review" link for REVIEWER role |
| All views | Remove raw localStorage.getItem("currentUser"), use shared user state |

### Chinese Messages

All `BusinessException` messages switched to Chinese:
- `"用户名已存在"`, `"密码错误"`, `"账号不存在"`, `"用户名和密码不能为空"`, `"邀请码无效"`, `"邀请码已被使用"`

---

## Module 2: Comments + Image Detail Page

### Database

```sql
CREATE TABLE comment (
    comment_id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    image_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    parent_id BIGINT UNSIGNED NULL,
    content TEXT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (image_id) REFERENCES image(image_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES user(user_id) ON DELETE CASCADE,
    FOREIGN KEY (parent_id) REFERENCES comment(comment_id) ON DELETE CASCADE
);
```

`parent_id`: NULL = top-level comment on image; non-NULL = reply to a parent comment. API validates: cannot reply to a reply (only one nesting level).

### API

| Method | Path | Description |
|--------|------|-------------|
| GET | `/images/{imageId}/comments` | Get comment tree with user info |
| POST | `/images/{imageId}/comments` | Post comment or reply (`{ content, parentId? }`) |
| DELETE | `/comments/{commentId}` | Delete own comment |

### Image Detail Page `/image/:id`

New route + `ImageDetailView.vue`.

**Layout**: Top half flex row (left: large image, right: comments panel). Bottom half: related images masonry grid.

- Comments display as threaded: replies indented 24px under parent
- "Reply" button on each comment expands inline input
- Related images matched by shared tags: `GET /images/{imageId}/related`

### Click/Double-click Changes

**PinCard component**:
- **Single click** → opens `ImagePreviewModal` overlay
- **Double click** → `router.push("/image/" + image.id)` navigates to detail page

This requires debouncing: click handler waits ~300ms before firing; if a second click arrives within that window, it's a double-click instead.

---

## Module 3: Review System + Review UI

### Database

```sql
ALTER TABLE image ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PENDING';
ALTER TABLE image ADD COLUMN review_reason TEXT NULL;
ALTER TABLE image ADD COLUMN reviewer_id BIGINT UNSIGNED NULL;
ALTER TABLE image ADD COLUMN review_time DATETIME NULL;
```

Statuses: `PENDING`, `APPROVED`, `REJECTED`.

### API

| Method | Path | Description |
|--------|------|-------------|
| GET | `/review/pending` | Get pending images (paginated, reviewer only) |
| POST | `/review/{imageId}/approve` | Approve image |
| POST | `/review/{imageId}/reject` | Reject image (`{ reason }`) |
| GET | `/images/{imageId}/status` | Get review status of an image |

Home/search image lists filter: only `status = 'APPROVED'`.

### Review Page `/review`

New route + `ReviewView.vue`. Only accessible to `ROLE = REVIEWER`.

- Grid/list of pending images
- Each card: image preview + [Approve] [Reject] buttons
- Reject button opens modal/dialog for rejection reason

### Upload Page Status Display

In `ProfileView`, each uploaded image shows a status badge:
- Yellow "审核中" (PENDING)
- Green "已通过" (APPROVED)
- Red "已拒绝" (REJECTED) — hover shows rejection reason + "重新提交" button

### Navigation

`PrimaryNav` shows "Review" link for reviewers (next to Favorites).

---

## Module 4: AI Auto-Tagging (Qwen3.6-flash)

### API

| Method | Path | Description |
|--------|------|-------------|
| POST | `/images/auto-tag` | Accept image file, return AI-generated tags |

### Implementation

- Endpoint accepts `multipart/form-data` (single image)
- Calls Qwen3.6-flash via OpenAI-compatible API
- Prompt (Chinese): "请分析这张图片的内容，返回 3-8 个描述性标签，以 JSON 数组格式返回。标签请用中文。"
- Returns `{ tags: ["风景", "日落", "海滩"] }`
- On AI failure: returns `{ tags: [] }`, does not block upload flow

### Configuration

```properties
vision.api.key=${VISION_API_KEY}
vision.api.url=https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions
vision.api.model=qwen3.6-flash
```

### Frontend

In `ProfileView` upload section:
- After file selection, "AI 识别标签" button becomes active
- Click → calls `/images/auto-tag` → returned tags populate tag list
- User can manually add/remove tags
- Button shows loading state during API call

---

## Implementation Order

1. **Module 1** — JWT auth + roles + Chinese messages (foundation)
2. **Module 2** — Comments + image detail page (core user features)
3. **Module 3** — Review system + review UI
4. **Module 4** — AI auto-tagging (Qwen3.6-flash)

Each module: backend first → frontend → verify end-to-end.

## New Backend Files

```
exception/BusinessException.java (modified — Chinese messages)
service/CommentService.java (new)
service/ReviewService.java (new)
service/VisionService.java (new)
dao/CommentDao.java (new)
entity/Comment.java (new)
dto/CommentRequest.java (new)
dto/ReviewRequest.java (new)
resource/CommentResource.java (new)
resource/ReviewResource.java (new)
filter/JwtAuthFilter.java (new)
util/JwtUtil.java (new)
```

## New Frontend Files

```
views/ImageDetailView.vue (new)
views/ReviewView.vue (new)
```

## Modified Frontend Files

```
router/index.js — add /image/:id, /review routes
services/api.js — JWT interceptor, new API functions
App.vue — user state via JWT
LoginView.vue — role selector, invitation code
PrimaryNav.vue — review link for reviewers
ProfileView.vue — AI tag button, review status
PinCard.vue — click/double-click behavior
HomeView.vue — click handler changes
SearchView.vue — click handler changes
FavoritesView.vue — click handler changes
styles.css — detail page, review page styles
```
