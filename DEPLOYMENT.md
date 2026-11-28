# MediSense — Cloud Deployment Guide (Vercel + Koyeb Native Java)

This guide provides step-by-step instructions for deploying MediSense to production using:
- **Frontend:** [Vercel](https://vercel.com) (React 19 + Vite SPA)
- **Backend:** [Koyeb](https://www.koyeb.com) (Native Java 17 Buildpack — **Strictly No Docker**)
- **Database:** Managed Cloud MySQL 8.0+ (e.g., [Aiven](https://aiven.io), [TiDB Cloud](https://tidbcloud.com), [Clever Cloud](https://clever-cloud.com), or [Railway](https://railway.app))
- **AI Engine:** Google Gemini API (optional, graceful fallback if omitted)
- **Facility Discovery:** OpenStreetMap (Overpass & Nominatim — free, no API key required)

---

## Target Architecture

```
[ User Browser ]
       │
       ▼ HTTPS
[ Vercel CDN ] (React 19 SPA)
       │
       ▼ HTTPS (/api/v1/* calls)
[ Koyeb Web Service ] (Native Java 17 Buildpack — No Docker)
       │
       ├──► [ Managed Cloud MySQL 8.0+ ] (Flyway V1–V4 auto-migrated)
       ├──► [ Google Gemini API ] (Clinical evidence synthesis)
       └──► [ OpenStreetMap API ] (Nearby healthcare facility discovery)
```

---

> ⚠️ **IMPORTANT PRIVACY & SECURITY NOTICE:**
> MediSense is an educational decision-support and academic demonstration platform. **User authentication and authorization (e.g., JWT/OAuth2/RBAC) are currently not implemented.** Assessment reference IDs (`MS-YYYYMMDD-XXXX`) are queryable by design for demonstration purposes.
> **DO NOT enter real, identifiable patient health information (PHI).** Use synthetic or anonymized test scenarios only. Full HIPAA/GDPR compliance controls must be added before any real clinical deployment.

---

## Step 1: Managed Cloud MySQL Database Setup

MediSense requires a MySQL 8.0+ compatible database.

### Recommended Providers:
1. **Aiven for MySQL** (Free trial / developer plans, full SSL support)
2. **TiDB Cloud** (Free Serverless tier, MySQL 8.0 wire-compatible, high availability)
3. **Clever Cloud** (Free MySQL add-on for student & personal projects)
4. **Railway** (On-demand MySQL instance)

### Setup Steps:
1. Create a MySQL database named `medisense` (or note your provider's database name).
2. Note your database credentials:
   - **Host:** e.g., `mysql-xxxx.aivencloud.com` or `gateway01.ap-southeast-1.prod.aws.tidbcloud.com`
   - **Port:** e.g., `3306` (or provider's custom port, e.g. `4000`)
   - **Database Name:** e.g., `medisense`
   - **Username:** your assigned database username
   - **Password:** your database password
   - **SSL:** Set `DB_SSL_ENABLED=true` (required by cloud providers).
3. **No manual schema creation is required.** Spring Boot’s Flyway migration engine will automatically apply migrations `V1` through `V4` on initial application boot, creating all 10 tables, indices, and medical topic seeds.

---

## Step 2: Deploy Backend on Koyeb (Native Java Buildpack — No Docker)

Koyeb supports Cloud Native Buildpacks out of the box, building and running Spring Boot applications on Java 17 without requiring Docker.

1. Sign in to your [Koyeb Dashboard](https://app.koyeb.com).
2. Click **Create Service** (or **Create App**).
3. Select **GitHub** as your deployment source and select your repository:
   `bhavishyagoyal1/MediSense`
4. Under **Builder**, select **Buildpack** (**DO NOT select Dockerfile**).
5. Configure service parameters:

| Configuration | Value | Notes |
|---|---|---|
| **Service Type** | `Web Service` | Default |
| **Branch** | `main` | Production branch |
| **Work Directory** | `backend` | Sets the build root to `/backend` |
| **Builder Type** | `Buildpack` | Native Cloud Native / Paketo Java buildpack |
| **Java Version** | `17` | Read from `backend/system.properties` (`java.runtime.version=17`) |
| **Build Command** | `chmod +x mvnw && ./mvnw clean package -DskipTests` | Builds the executable JAR |
| **Run Command** | `java -jar target/medisense-backend.jar` | Launches the executable Spring Boot fat JAR |
| **Instance Type** | `Nano` or `Micro` (Free Tier) | 512MB RAM minimum recommended |

6. In the **Ports & Routes** section:
   - **Port:** `8080` (HTTP)
   - **Path:** `/`
7. In the **Health Checks** section:
   - **Protocol:** `HTTP`
   - **Path:** `/api/v1/health`
   - **Port:** `8080`
8. Under **Environment Variables**, add:

| Key | Example Value | Description |
|---|---|---|
| `DB_HOST` | `mysql-xxxx.aivencloud.com` | Cloud MySQL host |
| `DB_PORT` | `3306` | Cloud MySQL port |
| `DB_NAME` | `medisense` | Database name |
| `DB_USERNAME` | `your_mysql_user` | MySQL username |
| `DB_PASSWORD` | `your_mysql_password` | MySQL password |
| `DB_SSL_ENABLED` | `true` | Enables SSL for managed cloud database |
| `GEMINI_API_KEY` | `your_gemini_api_key` | Optional (Free tier from Google AI Studio) |
| `GEMINI_MODEL` | `gemini-2.0-flash` | Default Gemini model |
| `GEMINI_TIMEOUT_MS` | `25000` | HTTP timeout in ms |
| `FRONTEND_ORIGIN` | `https://medisense.vercel.app` | **Set to your exact Vercel frontend URL** |

> **Alternative JDBC URL:** If your cloud provider provides a full connection string, you can set `SPRING_DATASOURCE_URL=jdbc:mysql://user:pass@host:port/db?useSSL=true` instead of separate `DB_*` variables.

9. Click **Deploy**.
10. Once deployed, Koyeb will assign a public HTTPS URL:
    `https://<your-app-name>-<org-name>.koyeb.app`
11. Test the health endpoint in your browser:
    `https://<your-app-name>.koyeb.app/api/v1/health`
    Expected response (HTTP 200 OK):
    ```json
    {
      "success": true,
      "data": {
        "status": "UP",
        "database": "HEALTHY",
        "placesProvider": "CONFIGURED",
        "modelService": "CONFIGURED (gemini-2.0-flash)",
        "knowledgeBase": "ACTIVE (14 Curated Topics)"
      }
    }
    ```

---

## Step 3: Deploy Frontend on Vercel

1. Sign in to your [Vercel Dashboard](https://vercel.com).
2. Click **Add New...** > **Project**.
3. Import the `bhavishyagoyal1/MediSense` GitHub repository.
4. Configure the project settings:

| Setting | Value | Notes |
|---|---|---|
| **Project Name** | `medisense` | Or custom name |
| **Framework Preset** | `Vite` | Automatically detected |
| **Root Directory** | Click Edit and select `medisense-react` | **Critical:** Must be `medisense-react` |
| **Build Command** | `npm run build` | Default |
| **Output Directory** | `dist` | Default |
| **Install Command** | `npm install` | Default |

5. Under **Environment Variables**, add:

| Key | Value | Notes |
|---|---|---|
| `VITE_API_BASE_URL` | `https://<your-koyeb-app>.koyeb.app/api/v1` | **Use your actual Koyeb backend URL** |

6. Click **Deploy**.
7. Vercel will install dependencies and compile the production bundle. `medisense-react/vercel.json` automatically ensures client-side routing works on hard refreshes.
8. Once live, note your Vercel URL: `https://medisense.vercel.app`.

---

## Step 4: Final Cross-Origin (CORS) Verification

1. In your **Koyeb Dashboard** > your service > **Settings** > **Environment variables**.
2. Verify that `FRONTEND_ORIGIN` matches your exact Vercel production domain:
   ```env
   FRONTEND_ORIGIN=https://medisense.vercel.app
   ```
3. Koyeb will re-deploy the service with the tightened CORS policy.
4. Open your live Vercel app (`https://medisense.vercel.app`) in your browser:
   - Check the DevTools Network tab to confirm calls to `/api/v1/*` complete with HTTP 200.
   - Run a symptom assessment to verify end-to-end database persistence.
   - Test the Hospital finder to verify free OpenStreetMap discovery.

---

## Local Development Verification

Your local development workflow remains 100% functional and completely independent of cloud infrastructure:

1. Local MySQL on port 3306.
2. In `backend/`: `.\mvnw.cmd spring-boot:run` (runs on `http://localhost:8080`)
3. In `medisense-react/`: `npm run dev` (runs on `http://localhost:5173`)
4. Development CORS automatically defaults to `http://localhost:5173,http://localhost:3000,http://127.0.0.1:5173`.
