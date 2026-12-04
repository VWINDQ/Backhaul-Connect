# Backhaul Connect frontend

Prototype ต้นแบบอยู่ใน docs/ui ส่วนโฟลเดอร์นี้เป็น application Phase 6 บน branch `feature/frontend`

ใช้ Node 24.22.3 และ npm 11.6.2 ในการตรวจครั้งนี้ เปิด isolated demo backend จาก docs/18-SYNTHETIC-DEMO.md แล้วใช้ terminal อีกหน้าต่าง

```sh
cd frontend
npm ci
npm run dev
```

Vite bind ที่ 127.0.0.1 และ proxy `/api` ไปยัง backend ที่ 127.0.0.1:8081 โดย default ตั้ง `BACKHAUL_API_ORIGIN` ใน `.env.local` เพื่อเปลี่ยน origin ฝั่ง dev server

```sh
npm run lint
npm run typecheck
npm run test
npm run build
npx playwright install chromium
npm run test:e2e -- e2e/public.spec.ts
```

สร้าง types ใหม่จาก contract ใน branch ด้วย `npx openapi-typescript ../backend/src/main/resources/openapi/phase5.json -o src/api/generated/phase5.ts`

ตอนนี้ landing และ account UI พร้อมสำหรับตรวจ integration แผนรองรับ operational workspace ทุกบทบาทอยู่ใน docs/ui การทดสอบ session และ concurrent writes กับ demo backend ยังรอ Java 21 และ Docker Compose

## Dependency versions

| Package | Version |
|---|---|
| `@eslint/js` | `9.36.0` |
| `@playwright/test` | `1.55.1` |
| `@tailwindcss/vite` | `4.1.13` |
| `@tanstack/react-query` | `5.90.2` |
| `@testing-library/jest-dom` | `6.8.0` |
| `@testing-library/react` | `16.3.0` |
| `@types/leaflet` | `1.9.20` |
| `@types/node` | `24.5.2` |
| `@types/react` | `19.1.16` |
| `@types/react-dom` | `19.1.9` |
| `@vitejs/plugin-react` | `5.0.4` |
| `eslint` | `9.36.0` |
| `eslint-plugin-react-hooks` | `5.2.0` |
| `jsdom` | `27.0.0` |
| `leaflet` | `1.9.4` |
| `lucide-react` | `0.544.0` |
| `openapi-fetch` | `0.17.0` |
| `openapi-typescript` | `7.9.1` |
| `prettier` | `3.6.2` |
| `react` | `19.1.1` |
| `react-dom` | `19.1.1` |
| `react-hook-form` | `7.63.0` |
| `react-leaflet` | `5.0.0` |
| `react-router` | `7.18.7` |
| `recharts` | `3.2.1` |
| `tailwindcss` | `4.1.13` |
| `typescript` | `5.9.3` |
| `typescript-eslint` | `8.74.0` |
| `vite` | `7.3.8` |
| `vitest` | `5.1.2` |
| `zod` | `4.6.7` |

## Phase7 integration follow-up (2026-12-04)

Mergedbaseline2be4b1e;Phase7fixesอยู่fix/phase7-frontendแยกbackendbranchดู[actualreport](reports/phase7/REPORT.md)และ[handoff](../docs/ui/10-PHASE7-INTEGRATION-HANDOFF.md). หยุดที่independentreviewไม่มีautomaticmerge/Phase8/deployment.

หลังfreshsyntheticseedตามdocs/18ให้รันจากrepositoryroot:`python3 frontend/scripts/run-acceptance-backend.py --env-file .env.demo`(8081;normalbackenddefault8080). ตรวจbackendhealthก่อนbrowsertests.`BACKHAUL_REAL_DEMO=1 npm run test:e2e -- --workers=1`ใช้actualSpring/MySQL/FIXTURE;`BACKHAUL_BROWSER_ENGINE=webkit`เลือกWebKit;`BACKHAUL_BROWSER_EXECUTABLE`เลือกactualinstalledChrome. macOSWebKitใช้localhost/Option-Tab;actualSafariไม่เท่ากับWebKit. Maptilescontrolledblankเพื่อไม่automateddownloadpublictiles;routeAPI/geometryไม่stub. LIVEsmoke/idleexpiryแยกmanualscriptsไม่อยู่defaultCIและห้ามrerunpublicproviderอัตโนมัติ.

`npm ci`ล็อกcompatibleTailwind4.1.18/cross-spawn7.1.2;audit0. เช็กtypesด้วย`node node_modules/openapi-typescript/bin/cli.js ../backend/src/main/resources/openapi/phase5.json -o src/api/generated/phase5.ts --check`. FrontendCIเพิ่มmain/OpenAPItrigger+realbackendbrowserjob;รอผลexactheadในsystemreport.
