# Reproducible synthetic demo — Phase5 review

ใช้เพื่อ demo/correctness เท่านั้น ไม่ใช่ observed shipment, scientific emission model หรือ Phase8 experiment. เตรียม fresh local MySQL schema แยกจาก development/production; script ไม่ overwrite/upsert/reset ข้อมูลเดิม และ normal backend startup ไม่มี automatic seed/public seed endpoint. ไม่แก้ frontend

## สร้าง environment และ isolated database

ต้องมี Java21/Maven Wrapper, Python3 และ Docker Compose ตาม README. จาก repository root:

```sh
python3 scripts/init-demo-env.py
docker compose --env-file .env.demo -f compose.demo.yaml config --quiet
docker compose --env-file .env.demo -f compose.demo.yaml up -d --wait mysql
python3 scripts/backend.py -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/demo-classpath.txt -DincludeScope=runtime
python3 scripts/seed-synthetic-demo.py --env-file .env.demo
```

init-demo-env สร้าง `.env.demo` (ignored,0600) ครั้งเดียวด้วย independent random DB/root/role passwords และ random quote key>=32bytes; ไม่ print ค่าและไม่เขียนทับไฟล์เดิม. Emails ใช้ reserved `@example.invalid` และ contact เป็น synthetic test input เท่านั้น ห้ามใช้ส่งข้อความ. Credentials ทั้งหมดรับผ่าน environment/private file ไม่ใช่ hardcoded reusable passwords. Operator environment overrides มีผลเหนือ file; ไม่มีการอ่าน/eval normal `.env` โดย seed wrapper. อย่าเปิด shell tracing/แนบ environment file ใน logs หรือ Git

Compose ใช้ image/digest MySQL เดิมโดยไม่ force ARM64, project/volume/database แยกตาม random instance และ bind เฉพาะ127.0.0.1:13307 โดย default. Port ซ้ำจะ fail ไม่หยุด service อื่น. หากต้องการ fresh reproducible run อีกชุด ให้สร้าง instance/environment ใหม่และเลือก unused port เช่น:

```sh
python3 scripts/init-demo-env.py --output .env.demo-second --port 13308
docker compose --env-file .env.demo-second -f compose.demo.yaml up -d --wait mysql
python3 scripts/seed-synthetic-demo.py --env-file .env.demo-second
```

การรันซ้ำกับ schema เดิมถูกปฏิเสธก่อน Flyway แม้ seed ก่อนหน้าสำเร็จหรือค้างบางส่วน; ไม่สร้างผลซ้ำและไม่ล้างข้อมูลเพื่อให้ดูเหมือนสำเร็จ. หยุดเฉพาะ demo containers โดยรักษา volume:

```sh
docker compose --env-file .env.demo -f compose.demo.yaml down
```

ไม่มีคำสั่งอัตโนมัติ drop/reset schema, delete volume หรือ overwrite credentials. เก็บ environment file ไว้หากต้องการกลับมาใช้ demo volume เดิม

## Controls และข้อมูลที่สร้างจริง

- Require explicit BACKHAUL_DEMO_SEED=SYNTHETIC_ONLY; fresh loopback JDBC URL พร้อม explicit port และชื่อ schema `backhaul_demo_*` เท่านั้น. ปฏิเสธ remote host/production profile/production environment/unexpected JDBC options ก่อน connect. การเลือก schema ว่างตรวจ information_schema ก่อน Flyway/application startup เพื่อไม่แตะ existing schema
- Application environment ของ seed แยกจาก host Spring properties; datasource/mode/quote key กำหนดตรงจาก validated demo config. Startup admin bootstrap ถูกปิดสำหรับ process นี้. Seed claim empty business tables + create Administrator ภายใน existing global write guard; concurrent second seed ไม่ผ่าน claim. Normal backend entry point คงเดิม
- สร้าง ACTIVE Carrier/Shipper/Administrator ด้วย BCrypt,7 vehicles/trips,4 shipment requests,3 bookings (PENDING/ACCEPTED/DELIVERED simulation),1 impact baseline. Vehicle/trip/request/quote/booking/tracking สร้างผ่าน approved services/policies/write guard; trusted operator bootstrap เท่านั้นที่สร้าง Admin/baselineโดยตรง ไม่มี public bypass endpoint
- Schedule คำนวณ UTC จาก invocation+7วัน: departure01:00, pickup latest+3h, delivery deadline+13h, final arrival+14h. ไม่มี fixed dates ที่หมดอายุเมื่อเปลี่ยนเดือน/ปี. Record simulated DELIVERED ณ seed invocation แม้ planned schedule อยู่อนาคต เป็น lifecycle demo ตาม manual tracking เดิม ไม่ใช่ real delivery หรือ historical data import
- ใช้ finite `routing/phase5-demo.json`, dataset phase5-demo-v1, FIXTURE ชัดเจนและไม่มี LIVE/public OSRM calls. ไม่สร้าง straight-line road routes. Unknown tuples503ตาม adapterเดิม. Geometry ของ fixture ไม่มีจริงจึง null แม้ผู้ใช้มีสิทธิ์หลัง acceptance
- สร้าง A/B/C/D ตาม approved sample ก่อน booking examples: Balanced B/A/D scores61.20/60.30/29.33 จาก execution จริง; Cถูกกรองน้ำหนัก. รายงาน manifest เก็บ initial result จาก actual MatchingService โดยไม่เก็บ signed tokens. เพิ่ม booking example trips ภายหลัง; PENDING trip ยัง OPEN/ไม่ reserve ดังนั้นอาจปรากฏใน search ถัดไปตาม business rule ห้ามแอบกรองเพื่อบังคับ demo rankingเดิม
- Delivered example มี original load400kg/1m³, cargo300kg/1.2m³, maximum1000kg/5m³; full utilization70%/44%, reserved share50%/50%. Synthetic reference cost3500, actual fixture quote1800 => estimate1700THB; synthetic factors0.5/0.1/1kgCO2/km, avoided separate distance10km => estimate-304kgCO2. Inputs เหล่านี้เป็น arbitrary correctness fixtures พร้อม SYNTHETIC provenance/assumptions ไม่ใช่ scientific/observed factors หรือผลประหยัดที่พิสูจน์แล้ว
- Current matching cohort ยังไม่ mature เพราะ latest pickup อยู่อนาคต; matchingSuccessRate=N/A/null. ไม่สร้าง fake past request หรือบังคับ denominator เพื่อให้ได้เปอร์เซ็นต์. Impact summary ใน manifest เป็น actual scoped service result, null/negative/coverage/provenance คงเดิม

stdout ตอนจบมี `SYNTHETIC_DEMO_MANIFEST=...` ระบุ actual IDs/schedule/initial ranks/impact example/limitations โดยไม่รวม credentials/tokens/private contact/geometry. Runtimeและactual seed durations ไม่ใช่ benchmark/full-search latency measurement. Partial failure ไม่ auto-reset/retry; ใช้ fresh isolated instance หลังตรวจสาเหตุ

## เปิด backend เพื่อใช้งาน demo ที่ seed แล้ว

Seed process ปิด application context เมื่อเสร็จ แต่ DB/volumeยังอยู่. Login ใช้ role credentials ใน private `.env.demo` ไม่ใช่ password ที่อยู่ใน repository. ใช้ ordinary backend ด้วย environment mapping ด้านล่าง (ไม่ print/eval secrets):

```sh
python3 - <<'PY'
import importlib.util
import os
from pathlib import Path
import subprocess
import sys
spec = importlib.util.spec_from_file_location('demo_env', 'scripts/seed-synthetic-demo.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
values = module.read_demo_environment(Path('.env.demo'))
env = {key: value for key, value in os.environ.items() if not key.startswith("SPRING_")}
env.update({
    'BACKHAUL_DB_URL': values['BACKHAUL_DEMO_DB_URL'] + '?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true',
    'MYSQL_USER': values['BACKHAUL_DEMO_DB_USER'],
    'MYSQL_PASSWORD': values['BACKHAUL_DEMO_DB_PASSWORD'],
    'BACKHAUL_QUOTE_SECRET': values['BACKHAUL_DEMO_QUOTE_SECRET'],
    'BACKHAUL_ROUTING_MODE': 'FIXTURE',
    'SPRING_PROFILES_ACTIVE': 'synthetic-demo',
    'BACKHAUL_ADMIN_EMAIL': '', 'BACKHAUL_ADMIN_PASSWORD': '', 'BACKHAUL_ADMIN_PHONE': '',
    'SERVER_ADDRESS': '127.0.0.1', 'SERVER_PORT': '8081',
})
raise SystemExit(subprocess.call([sys.executable, 'scripts/backend.py', 'spring-boot:run'], env=env))
PY
```

ใช้ operator environment ที่ไม่มี production Spring profile/config override เช่นเดียวกับ seed. ตัวอย่างนี้เปิด demo backend local8081 เท่านั้น ไม่ deploy และไม่แก้ frontend. อ่าน `/api/v1/auth/csrf` ก่อน login และทุก write ส่ง returned CSRF header; ขอ token ใหม่หลัง login/logoutตาม handoff. `/v3/api-docs`/Swagger ต้อง login. อย่า reuse manifest token (ไม่มี token) ให้ขอ fresh matching/route quote10นาทีจาก API

Admin self/last-active safety409ทำงานกับ demoด้วย (เริ่มมี Administratorเพียง1คน); BR54OPEN trip/Pending/Active work blockersคงเดิม. ไม่มี bypass เพื่อให้ demo suspend หรือ trackingผิดลำดับผ่าน

## Verification และ scope

`DemoSeedConfigTest` ตรวจ opt-in/credentials/local target/profile/query validation; `SyntheticDemoSeedIT` ใช้ actual isolated MySQL และ actual FIXTURE/domain servicesตรวจcounts/ranking/booking/impact/future dates/hash/no-overwrite rerun; Python testsตรวจprivate env/no overwrite/no shell evaluation. Actual CLI/Compose smoke และ final full regression บันทึกใน tests/reports/phase5-independent-review. Full-search latency/provider capacityยังเป็นงาน Phase7–8ที่ต้องได้รับอนุมัติ; ห้าม load-test public OSRM และไม่ fabricateผล performance
