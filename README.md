# Unimart – Full project
- `ecommerce-backend/`  Spring Boot API  (README inside)
- `ecommerce-frontend/` React app        (README inside)

Quick start
1. MySQL: run `ecommerce-backend/database/schema.sql` (optional demo data: `database/seed_products.sql`).
2. Backend: edit your MySQL password in `src/main/resources/application.properties`, then `mvn spring-boot:run`. No secret key needed.
3. Frontend: `npm install && npm run dev`.
4. Customer: http://localhost:5173/login   Admin: http://localhost:5173/admin/login  (admin@shop.com / Admin@12345)
5. Chatbot AI: set `GEMINI_API_KEY` (Google AI Studio key) before starting the backend. Works without it using built-in answers.
