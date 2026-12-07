# Unimart – Frontend (React 18 · Vite · React Router · Axios · Context API · Recharts)

```
ecommerce-frontend/
├── package.json · vite.config.js · index.html · .env.example
└── src/
    ├── components/  Navbar, Footer, ProductCard, SearchBar, CategoryCard, CartItem, Loader, ProtectedRoute, AddressForm
    ├── pages/       Home, Login, Register, ForgotPassword, ResetPassword, Products, ProductDetails, Cart, Checkout,
    │                PaymentSuccess, PaymentFailed, MyOrders, OrderDetails, Profile, Wishlist, AdminDashboard, admin/AdminPages
    ├── services/    api.js, authService, productService, cartService, orderService, paymentService, adminService
    ├── context/     AuthContext, CartContext
    ├── layouts/     CustomerLayout, AdminLayout
    ├── hooks/ · utils/ · assets/ · App.jsx · main.jsx · index.css
```
Palette (CSS variables in `src/index.css`, matched to the ShopEase reference design): Purple `#5B3FE0`, Violet `#8B5CF6`, Dark purple `#1E1240` (banners), Page background `#F6F7FB`, White cards, with blue/green/orange icon tiles.

## 1. Prerequisites
Node 18+ and the **backend running** on `http://localhost:8080` (see the backend README).

## 2. Run (development)
```bash
npm install
npm run dev          # http://localhost:5173
```
Vite proxies `/api` and `/uploads` to `http://localhost:8080`, so no CORS setup is needed in dev. If your backend is elsewhere, edit `server.proxy` in `vite.config.js`.

## 3. Build & deploy
```bash
VITE_API_URL=https://api.yourshop.com npm run build     # output in dist/
```
(Windows PowerShell: `$env:VITE_API_URL="https://api.yourshop.com"; npm run build`.)
Deploy `dist/` to Netlify/Vercel/Nginx with an SPA fallback (all routes → `index.html`). Add your frontend URL to the backend's `CORS_ORIGINS`.

## 4. Using the app
- Customer: register → browse → cart (coupon) → checkout (add address) → pay with Razorpay test mode → track orders, cancel, return, download invoice.
- Admin: log in with the seeded admin account → **Admin** link in the navbar → dashboard, products (with image upload), categories, orders/returns, customers, payments/refunds, coupons, inventory.
- Razorpay Checkout loads from `checkout.razorpay.com`; only the public key id reaches the browser.

## 5. Notes
- The production build was verified (`npm run build`).
- JWT is stored in `localStorage` (simple; consider httpOnly cookies for higher security).
- Newsletter form is UI-only. Invoices download as printable HTML.

## 6. Admin dashboard (separate sign-in)
Open **`/admin/login`** (calls `POST /api/admin/auth/login`). Non-admin accounts are rejected. After login you get:
Dashboard · Products (add, edit, delete, restore, upload/remove images) · Categories (with image) · Orders & Returns · Customers · Payments (refund) · Coupons · Inventory · **Users & Admins** (create customers/admins) · **Settings** (change password).
Deleting a product removes it permanently if it was never ordered; otherwise it is deactivated and can be restored.

## 7. Layout & separate sign-ins
- Sidebar + top bar layout (drawer menu and bottom tab bar on mobile), stat cards, dark-purple banner, Top Categories panel, compact product cards with a cart button.
- **Customers:** `/login` (split-screen page). Admin accounts are rejected there with a hint to use the admin page.
- **Admins:** `/admin/login` (separate dark page, separate API `/api/admin/auth/login`). Customer accounts are rejected there.

## 8. What's new in this version
- **Chat with us** floating assistant on every customer page (calls the backend `/api/chat`, powered by Gemini or Hugging Face when a key is set, shows product cards inside the chat, quick-reply chips, typing animation, mobile friendly).
- **Shop page** redesigned Flipkart/Amazon style: category strip, "Sort By" bar (Popularity, Price low/high, Newest, Top Rated), no filter sidebar, green rating pills, discount and free-delivery labels.
- **Cart** rebuilt: fixed-size image box (images are never stretched or cropped), details always top-aligned, quantity/remove controls, line totals and a sticky Price details panel.
- **Animations:** auto-rotating hero carousel with floating product images and animated gradient, scroll-reveal sections, staggered product grid, hover zoom, cart badge bump, page fade-in (disabled automatically for users who prefer reduced motion).
