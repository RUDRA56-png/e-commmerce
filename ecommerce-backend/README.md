# Unimart – Backend (Spring Boot 3.3 · Java 21 · Maven · MySQL · JWT · Razorpay)

```
ecommerce-backend/
├── pom.xml
├── src/main/java/com/ecommerce/   config · controller · service · repository · entity · dto · security · exception · enums
├── src/main/resources/application.properties
├── database/schema.sql            MySQL 8 schema
├── NovaCart.postman_collection.json
└── .env.example
```

## 1. Prerequisites
Java 21, Maven 3.9+, MySQL 8, Razorpay account (Test Mode keys).

## 2. Database
```bash
mysql -u root -p < database/schema.sql      # or run schema.sql in MySQL Workbench
```

## 3. Configuration (no secret key prompt any more)
Open `src/main/resources/application.properties` and change one line: `spring.datasource.password=${DB_PASSWORD:root}` -> put your MySQL password in place of `root`.
That is all you need locally:
- **JWT secret:** leave `JWT_SECRET` unset. The app generates one on first start and saves it to `data/jwt-secret.txt` (kept across restarts, git-ignored). In production set `JWT_SECRET` (`openssl rand -base64 64`).
- **Admin account:** created on first start as `admin@shop.com` / `Admin@12345` (set `ADMIN_PASSWORD` to change; change it before going live).
- **Razorpay (payments):** set `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` (test keys) and `RAZORPAY_WEBHOOK_SECRET` when you want to test payments.
- **Chatbot (Gemini / Hugging Face):** see section 10.
Environment variables always override the file (`export NAME=value`, PowerShell `$env:NAME="value"`, or IntelliJ run configuration).
Optional: `DB_URL`, `DB_USERNAME`, `UPLOAD_DIR`, `CORS_ORIGINS`, `DDL_AUTO` (default `update`).

## 4. Run
```bash
mvn spring-boot:run          # http://localhost:8080
```
Admin login: `admin@shop.com` / your `ADMIN_PASSWORD`.

## 5. Payment flow
`POST /api/orders` → `POST /api/payments/create-order` → Razorpay Checkout (frontend) → `POST /api/payments/verify` (signature + status check) → order CONFIRMED, stock reduced, cart cleared. `POST /api/payments/webhook` runs the same idempotent confirmation (duplicate deliveries are safe).
Webhook setup: Razorpay Dashboard → Webhooks → URL `https://<public-host>/api/payments/webhook`, events `payment.captured`, `payment.failed`, `order.paid`, secret = `RAZORPAY_WEBHOOK_SECRET` (use ngrok locally).
Test card `4111 1111 1111 1111`, any future expiry/CVV; test UPI `success@razorpay`.

## 6. Main API groups
`/api/auth/**` · `/api/products`, `/api/categories` (public GET) · `/api/cart` · `/api/wishlist` · `/api/addresses` · `/api/orders` · `/api/payments` · `/api/admin/**` (ROLE_ADMIN only).

## 7. Postman
Import `NovaCart.postman_collection.json`, run **Login customer** and **Login admin** first (tokens are saved to collection variables; replace `<ADMIN_PASSWORD>`). Folders cover registration validation/duplicates, JWT/401/403, product CRUD, cart + stock limits, coupons, checkout, payment success/failure/bad signature, webhook, cancellation and admin authorization.

## 8. Deployment
`mvn clean package -DskipTests` → `java -jar target/ecommerce-backend-1.0.0.jar` (Docker base: `eclipse-temurin:21-jre`). Use managed MySQL, HTTPS, set `CORS_ORIGINS` to the deployed frontend, persist `UPLOAD_DIR` on a volume (or move images to S3), switch to live Razorpay keys only after testing.

## 9. Known limits
- Written but **not compiled** by the author (no JDK/Maven in the authoring sandbox). Expect small first-run fixes.
- Concrete service classes (no interface/impl split).
- Forgot-password OTP is printed in the log (dev only); connect email/SMS before production.
- No automated tests, rate limiting, or S3 storage.

## 10. Admin API (separate from customer auth)
| Endpoint | Purpose |
|---|---|
| `POST /api/admin/auth/login` | Admin-only login (public). Non-admin accounts get **403**. Returns `{token, user}` |
| `POST /api/admin/auth/logout`, `GET /api/admin/auth/me`, `PUT /api/admin/auth/change-password` | Admin session / password |
| `GET /api/admin/admins`, `POST /api/admin/users` | List admins; create a customer or another admin (`"admin": true`) |
| `POST/PUT /api/admin/products`, `DELETE /api/admin/products/{id}`, `PUT /api/admin/products/{id}/restore` | Add / edit / delete / restore products |
| `POST /api/admin/products/{id}/images`, `DELETE …/images/{imageId}` | Product images |
| `POST/PUT/DELETE /api/admin/categories`, `POST /api/admin/categories/{id}/image` | Categories + image |
| `GET/POST/PUT/DELETE /api/admin/coupons` | Coupons |
| `GET /api/admin/orders`, `PUT /api/admin/orders/{id}/status`, returns, customers, payments, dashboard, reports | Management & analytics |

**Product delete:** if the product was never ordered it is deleted **permanently** (images, cart/wishlist entries and reviews too) and the API returns `{"result":"DELETED"}`. If it appears in past orders it is only **deactivated** (hidden from the store, order history kept) and returns `{"result":"DEACTIVATED"}`; use `/restore` to bring it back.
Everything under `/api/admin/**` except `/api/admin/auth/login` requires `ROLE_ADMIN`.

### Reset admin password via SQL
```sql
USE ecommerce_db;
UPDATE users SET password='$2b$10$zE8GPKdLJP7oDciLM.eb/up6ll0donVLiAk05WuxU1REb6hbeRBzG', active=1 WHERE email='admin@shop.com';  -- password: Admin@12345
```
Change it right after logging in.

Note: `POST /api/auth/login` (customers) now rejects admin accounts with 400; admins must use `POST /api/admin/auth/login`. `GET /api/categories` now includes `productCount`.

## 10. "Chat with us" assistant (Google Gemini, Hugging Face or built-in)
- Endpoint: `POST /api/chat` (public, 20 messages/minute per IP).
  Request: `{"messages":[{"role":"user","content":"show me headphones"}]}` (max 12 messages, 500 characters each).
  Response: `{"reply":"...","products":[{id,name,price,image}],"source":"gemini|huggingface|faq"}`.
- The server finds matching products in your database and passes only those to the model, so it cannot invent prices. It also knows your delivery, return and payment rules.
- **Gemini (recommended):** create a free key at https://aistudio.google.com/apikey and start the backend with `GEMINI_API_KEY=AIza...`. Default model `gemini-2.5-flash`; change with `GEMINI_MODEL` (any Gemini model your key can use).
- **Hugging Face (optional fallback):** `HF_API_KEY=hf_...` (+ optional `HF_MODEL`).
- **`CHAT_PROVIDER`**: `auto` (default: Gemini if its key is set, then Hugging Face, then built-in answers), or force `gemini`, `huggingface` or `faq`.
- **No key at all:** the chatbot still works with built-in answers (delivery, returns, payments, order tracking, product search); `source` is `faq`. If a model call fails or times out it falls back automatically.
- Keys stay on the server (Gemini key is sent in the `x-goog-api-key` header) and are never sent to the browser.

Run example (Linux/macOS): `GEMINI_API_KEY=AIza... mvn spring-boot:run`   PowerShell: `$env:GEMINI_API_KEY="AIza..."; mvn spring-boot:run`
