# BMW V6 FamGateway Backend (Render Ready)

Node.js + Express bridge connecting **BMW V6 VIP** Android in-app WebView checkout & **BMW V6 Admin** gateway controls to `https://famgateway.in`.

## Deploy on Render

1. Push this repository to GitHub.
2. On **Render**, click **New + -> Web Service** and connect your repository.
3. Configure:
   - **Root Directory**: `famgateway-backend`
   - **Runtime**: `Node`
   - **Build Command**: `npm install`
   - **Start Command**: `npm start`
4. Optional Environment Variables (Render -> Environment):
   - `FAMGATEWAY_BASE_URL`: `https://famgateway.in` (default)
   - `FAMGATEWAY_WEBHOOK_SECRET`: Webhook HMAC secret from FamGateway dashboard
5. After Render deploys, copy your Render URL (e.g. `https://bmw-v6-gateway.onrender.com`), open **BMW V6 Admin**, go to the **Gateway** tab, paste your **Famgateway API Key** and **Backend URL**, tap **Test URL**, and tap **Save**.
