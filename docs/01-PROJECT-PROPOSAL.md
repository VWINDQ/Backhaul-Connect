# Backhaul Connect — Project Proposal & Feasibility

**Phase 0 | Approved | Version 1.0 | University OOP project**

เอกสาร Markdown นี้รวบรวมข้อเสนอ Phase 0 ที่ผู้ใช้อนุมัติแล้ว โดยจัดรูปแบบเพื่อใช้เป็น project context ของ Codex. ข้อมูลตัวอย่างเป็นข้อมูลสมมติ ไม่ใช่ผลทดลอง. รายละเอียดเชิงบรรทัดฐานให้ยึด Phase 1 (`02-REQUIREMENTS.md`, `03-BUSINESS-RULES.md`, `04-ACCEPTANCE-CRITERIA.md`); Phase 2 เป็น approved design และไม่เปลี่ยนข้อกำหนดที่อนุมัติโดยอัตโนมัติ.

## 1. Project name
- English: Backhaul Connect: Smart Backhaul Matching and Shared Logistics Platform
- Thai: ระบบจับคู่รถขนส่งเที่ยวกลับกับสินค้าชุมชนเพื่อเพิ่มประสิทธิภาพการขนส่ง
- Type: Logistics Web Application / Sustainable Transportation
- Team: นักศึกษาวิทยาการคอมพิวเตอร์ 2–4 คน
- Concept: เปลี่ยนพื้นที่บรรทุกที่ไม่ได้ใช้งานให้เป็นโอกาสทางเศรษฐกิจของเกษตรกรและผู้ประกอบการรายย่อย

## 2. Executive summary
ระบบจับคู่รถขนส่งเที่ยวกลับหรือรถที่มีพื้นที่บรรทุกเหลือกับเกษตรกรและผู้ประกอบการรายย่อยที่ต้องส่งสินค้าในเส้นทางเดียวกันหรือใกล้เคียงกัน Smart Backhaul Matching Engine ตรวจสอบความจุ ประเภทสินค้า เวลา เส้นทาง และงบประมาณก่อนให้คะแนนและจัดอันดับ ผู้ใช้เปรียบเทียบเส้นทางและราคา ส่งคำขอจอง ติดตามสถานะ และดูผลกระทบโดยประมาณได้ ระบบมุ่งแสดง OOP, OOAD, SOLID และ Strategy Pattern ผ่าน Business Logic ที่ทำงานจริง ไม่ใช่เพียง CRUD หรือ Static UI.

## 3. Background & problem statement
รถขนส่งที่เดินทางกลับต้นทางโดยไม่มีสินค้า (Empty Running) หรือมีพื้นที่เหลืออาจสูญเสียโอกาสใช้ทรัพยากรและสร้างรายได้ ขณะที่ธุรกิจชุมชนมีข้อจำกัดด้านต้นทุนและการเข้าถึงตลาด การค้นหาคู่ขนส่งที่เหมาะสมยังมีหลายข้อจำกัดและใช้เวลาตัดสินใจ ระบบเสนอการนำเที่ยวรถที่มีอยู่แล้วมาใช้แทนการเพิ่มเที่ยวแยกเมื่อสามารถทำได้.

Research question: ระบบจับคู่รถเที่ยวกลับโดยประเมินหลายปัจจัยสามารถเพิ่มประสิทธิภาพการใช้พื้นที่บรรทุกและลดต้นทุนโดยประมาณเมื่อเทียบกับการจับคู่แบบพื้นฐานได้หรือไม่?

## 4. Objectives
1. พัฒนาเว็บแอปพลิเคชันจับคู่รถเที่ยวกลับกับผู้ต้องการส่งสินค้า
2. ออกแบบอัลกอริทึมประเมินความเหมาะสมจากหลายปัจจัย
3. ประยุกต์ OOP, OOAD, UML และ Design Patterns
4. เปรียบเทียบประสิทธิภาพของ Matching Strategies
5. ประเมินศักยภาพลดต้นทุนและเพิ่มประสิทธิภาพการใช้ทรัพยากร

## 5. Target users & expected social impact
- Carrier: คนขับรถ เจ้าของรถกระบะ/รถบรรทุก และผู้ประกอบการขนส่งที่มีความจุเหลือ
- Shipper: เกษตรกร วิสาหกิจชุมชน ร้านค้า และผู้ประกอบการรายย่อย
- Administrator: ผู้ดูแลบัญชีและภาพรวมระบบ

ผลที่คาดหวัง: ลดต้นทุนของ Shipper, เพิ่มโอกาสรายได้ของ Carrier, เพิ่มการเข้าถึงตลาด, ลดเที่ยวเปล่าหรือเที่ยวแยกที่หลีกเลี่ยงได้, เพิ่ม utilization และอาจลดการใช้เชื้อเพลิง/CO₂. เชื่อมโยงเชิงแนวคิดกับ SDG 8, 9, 12, 13. ยังไม่ใช่ผลที่พิสูจน์จากการทดลอง.

## 6. Differentiation
แนวคิด backhaul matching มีอยู่แล้วในงานวิจัยและแพลตฟอร์มเชิงพาณิชย์ (เช่น Deliveree) ไม่อ้างว่าเป็นระบบแรกหรือคู่แข่งไม่มีฟีเจอร์ดังกล่าว. จุดเน้นที่เสนอ: กลุ่มธุรกิจชุมชน, การใช้เที่ยวรถเดิม, explainable score, selectable strategies, route comparison, impact estimates และ modular OOP design. Proposed Application Gap ยังไม่ใช่ Research Gap ที่ยืนยันจาก systematic review.

## 7. Core features & MVP scope
| Feature | MVP |
|---|---|
| User Management | Login/Register และ Carrier/Shipper/Admin |
| Vehicle & Backhaul Trip Management | เพิ่มรถ ประกาศเที่ยวกลับ เส้นทาง เวลา ความจุ |
| Shipment Request | สินค้า น้ำหนัก ปริมาตร จุดรับส่ง เวลา งบ |
| Smart Matching | Hard constraints, score, ranking, explanation |
| Strategies | Distance, Cost, Balanced (default) |
| Route Comparison | Interactive map, original/new route, detour, duration, estimated price |
| Booking | ส่งคำขอ ยืนยัน/ปฏิเสธ ยกเลิก ตรวจสอบความจุซ้ำ |
| Tracking | Carrier อัปเดตสถานะด้วยตนเอง |
| Impact Dashboard | ตัวชี้วัดพื้นฐานและสมมติฐาน |
| Admin | จัดการบัญชี/ตรวจสอบข้อมูลเบื้องต้น |

Scope constraints: ขนส่งทางถนนในประเทศไทย; รถกระบะและรถบรรทุกทั่วไป; สินค้าทั่วไป/เกษตรกรรมที่ไม่อันตรายและไม่ต้องควบคุมอุณหภูมิ; เที่ยวมีต้นทาง/ปลายทางหลักหนึ่งจุดต่อประเภท; เพิ่ม pickup/drop-off อย่างละหนึ่งจุด; หนึ่งเที่ยวรถมี confirmed active booking ได้เพียงหนึ่ง; ราคาเป็นประมาณการ.

Out of scope: Shared Cargo หลายผู้ส่ง, live GPS, payment gateway, multi-stop optimization, AI/ML, native mobile app, cold chain, dangerous cargo, insurance, dynamic pricing/auction. Capacity/Eco-Friendly strategies เป็นฟีเจอร์เสริม ไม่อยู่ใน MVP.

## 8. OOP and design patterns
| Principle | Application |
|---|---|
| Encapsulation | BackhaulTrip ควบคุมความจุ; Booking ควบคุมสถานะ |
| Abstraction / Interface | MatchingStrategy, RoutingService |
| Inheritance | User → Carrier/Shipper/Administrator; Vehicle subclasses เป็นแนวคิด Phase 0 เท่านั้น |
| Polymorphism | MatchingEngine ใช้ Strategy ผ่าน interface |
| Association | Booking เชื่อม Trip และ Request |
| Aggregation | Carrier จัดการ Vehicle |
| Composition | ShipmentRequest ประกอบด้วย Cargo |
| SOLID | แยก matching, routing, cost, booking, impact และ persistence |

Strategy เป็น pattern หลัก; Repository ควรใช้; Factory เมื่อจำเป็น; Observer และ full State Pattern เป็นทางเลือกภายหลัง (MVP ใช้ Enum + guarded transitions). ไม่ฝืนใช้ pattern ที่ไม่มีความจำเป็น.

## 9. Conceptual architecture & stack
Layered Architecture / Modular Monolith: React + TypeScript + Tailwind CSS → REST API (Java Spring Boot, Spring Security) → Application Services → Domain Entities / Interfaces; Infrastructure adapters: Spring Data JPA/Hibernate, MySQL, Routing Service (OSRM); Leaflet + OpenStreetMap สำหรับแผนที่. เครื่องมือที่เสนอ: JUnit, Mockito, Postman, PlantUML, Git/GitHub, Docker Compose (ถ้าจำเป็น). Java แสดง OOP และ UML mapping ได้ชัดเจน; ไม่ต้องใช้ AI/ML. Phase 3 จะกำหนด architecture, schema, API และ versions จริง.

Conceptual class relationships (Phase 0, ไม่ใช่ final UML): User generalization → Carrier, Shipper, Administrator; Carrier 1 : 0..* Vehicle; Vehicle 1 : 0..* BackhaulTrip; BackhaulTrip owns Route; Route uses Location; Shipper 1 : 0..* ShipmentRequest; Request owns Cargo and uses Location; Booking links one Trip and one Request; MatchingEngine depends on MatchingStrategy and RoutingService; Distance/Cost/Balanced implement MatchingStrategy. ดู `05-OOAD-DESIGN.md` และ `uml/` สำหรับ Phase 2 approved design.

## 10. Smart Matching concept
1. เลือกเที่ยว OPEN ที่พร้อมรับสินค้า
2. กรองความจุน้ำหนัก/ปริมาตรและประเภทสินค้า
3. ประเมิน route, time, detour, price และตรวจข้อจำกัดที่เหลือ
4. Normalize factors เป็น 0–1 แล้วคำนวณ score เฉพาะ candidates ที่ผ่านทุกเงื่อนไข
5. เรียงลำดับและแสดง score breakdown

Phase 0 formula: Sd = 1 − detour/maxDetour; Sc = 1 − estimatedCost/budget; Su = (cargoWeight/remainingWeight + cargoVolume/remainingVolume)/2; Score = 100 × (wd×Sd + wc×Sc + wu×Su). Weights: Distance (1,0,0), Cost (0,1,0), Balanced (0.45,0.35,0.20). ตัวหารต้องเป็นบวก; weights ไม่ติดลบและรวมเป็น 1. สูตรและกฎละเอียดอยู่ใน Phase 1; DR-07 จาก Phase 2 อนุมัติแล้วตาม 11-DECISIONS.md. Score ไม่ใช่ probability. Complexity O(n + k log k) เมื่อ route metrics พร้อมและ k candidates ผ่านข้อจำกัด ไม่รวม routing calls.

## 11. Demo scenario
Carrier มีรถกลับเชียงใหม่ → กรุงเทพฯ เหลือ 600 kg / 2.4 m³; Shipper จากลำพูนส่งลำไยที่เหมาะกับรถทั่วไป 300 kg / 1.2 m³ งบ 2,500 THB. สร้างเที่ยวและคำร้อง → matching → เปลี่ยน strategy → เปรียบเทียบ route → submit booking → Carrier accept → อัปเดต pickup/in transit/delivered → dashboard. ทดสอบน้ำหนัก/ประเภท/เวลาไม่ผ่านและการยืนยันพร้อมกันด้วย.

ตัวอย่างสมมติราคาแยกเที่ยว 3,500 บาท เทียบ backhaul 1,800 บาท ผลต่าง 1,700 บาท (48.6%); ไม่ใช่ราคาตลาดหรือผลจริง. สถานะ Matched ไม่เท่ากับการจอง; ต้อง revalidate ก่อนยืนยัน.

## 12. Related research (references carried forward from Phase 0)
- Yang, R. (2024). *Geographic Imbalance, Search Frictions, and Regulation: Causes of Empty Miles in Freight Trucking.* World Bank Policy Research Working Paper. https://trid.trb.org/View/2381785 — Phase 0 รายงานค่าเฉลี่ย empty miles จากการศึกษาหลายประเทศประมาณ 29% ไม่ใช่สถิติไทย.
- Goetschalckx, M., & Jacobs-Blecha, C. (1989). *The vehicle routing problem with backhauls.* European Journal of Operational Research, 42(1), 39–51. https://doi.org/10.1016/0377-2217(89)90057-X — พื้นฐาน routing with backhauls; โครงการไม่ได้แก้ VRPB เต็มรูปแบบ.
- Muckell, J., Cao, Q., Mackenzie, P., Messier, D., & Salvo, J. (2009). *Toward an Intelligent Brokerage Platform: Mining Backhaul Opportunities in Telematics Data.* Transportation Research Record. https://doi.org/10.3141/2097-01 — automated backhaul opportunity discovery.
- McKinnon, A. C., & Ge, Y. (2006). *The potential for reducing empty running by trucks: A retrospective analysis.* International Journal of Physical Distribution & Logistics Management, 36(5), 391–410. https://doi.org/10.1108/09600030610676268 — ข้อจำกัดของการลด empty running ใน food supply chains.

รายการอ้างอิงถอดจาก Phase 0 เดิม ไม่ได้ตรวจสอบ metadata/links ซ้ำในการจัดทำไฟล์นี้; ต้องยืนยันก่อนส่งรายงานวิชาการฉบับจริง. ห้ามสร้าง citation, statistics หรือผลการทดลองเพิ่มเอง.

## 13. Evaluation plan
Baseline: First Feasible Match. Compare Distance, Cost, Balanced ภายใต้ constraints, dataset, order และ booking rules เดียวกัน. Synthetic datasets (trips/requests): Small 20/50, Medium 100/250, Large 500/1000; อย่างน้อย 10 ชุดด้วย deterministic seed ตามข้อเสนอ. Precompute route metrics เพื่อวัด algorithm time แยกจาก network. Metrics: matching success, execution time, weight/volume utilization, average detour, estimated cost, estimated CO₂ avoided, task completion, satisfaction. CO₂ ต้องมี baseline ทั้งเที่ยวรถเดิมและเที่ยวแยกที่หลีกเลี่ยงได้; ผลต่างติดลบได้. หากข้อมูลไม่พอแสดง N/A. Usability study เบื้องต้น 10–15 คน; หากเป็นนักศึกษาให้เรียกว่า proxy users ไม่สรุปแทนเกษตรกร/Carrier จริง. ห้ามสร้างผลก่อนทดลอง.

## 14. Feasibility, timeline & roles
แผนเสนอ 8 สัปดาห์ (ปรับตามกำหนดรายวิชา): สัปดาห์ 1 proposal/requirements; 1–2 OOAD; 2 architecture/database; 3–4 backend; 4–5 matching; 3–6 frontend; 6–7 integration/testing; 7 evaluation; 7–8 deployment/report. เริ่มแต่ละ Phase เมื่อได้รับอนุมัติ.

- 2 คน: backend/algorithm และ frontend/integration
- 3 คน: backend/database, matching/routing, frontend/integration
- 4 คน: backend, algorithm, frontend, integration/QA
ทุกคนร่วม UML, review, report และ demo.

| Risk | Mitigation |
|---|---|
| Scope creep | จำกัด single confirmed booking, manual tracking |
| Routing API instability | Cached route data / labelled mock routing for demo, ไม่สร้างข้อมูลจริงขึ้นเอง |
| Concurrent booking | Atomic transaction, revalidation, locking mechanism to be designed |
| Missing real data | Synthetic dataset, ระบุ limitations |
| Unfamiliar framework | ทดลอง CRUD / unit tests ขนาดเล็ก |
| Unvalidated weights | Sensitivity analysis |
| Cost/CO₂ inaccurate | Explicit baseline and assumptions |
| UML/code mismatch | Review and traceability |
| Privacy | Role and ownership restrictions |

Public routing services มีข้อจำกัดด้านโหลดและ routing profile อาจไม่เหมาะกับรถบรรทุกจริง; MVP เป็นการประมาณ ไม่ใช่ certified truck navigation. Marketplace cold start, lack of real-world data, greedy matching not globally optimal และ integration complexity เป็น limitations. ประเมินว่าเหมาะกับกลุ่ม 2–4 คนเมื่อควบคุม scope เท่านั้น.

## 15. Consult questions & suggested answers
| Question | Answer |
|---|---|
| ทำไมทำโครงการนี้? | ใช้เที่ยวรถที่มีอยู่เพื่อเพิ่มโอกาสธุรกิจชุมชน |
| ต่างจากแพลตฟอร์มอื่นอย่างไร? | Explainable matching, selectable strategies, community focus; ไม่อ้างความใหม่ทั้งหมด |
| OOP อยู่ที่ไหน? | Domain invariants, Strategy, interfaces และ SOLID |
| ทำไมใช้ Strategy? | เปลี่ยนเกณฑ์จัดอันดับโดยไม่แก้ engine |
| Algorithm ทำอย่างไร? | Hard constraints ก่อน normalization/scoring/ranking |
| ต้องใช้ AI ไหม? | ไม่จำเป็น; rule-based scoring อธิบายได้ |
| ทำไมไม่เขียน routing เอง? | ขอบเขตคือ matching ไม่ใช่ full routing engine |
| ป้องกัน overbooking อย่างไร? | Revalidate ใน atomic transaction |
| พิสูจน์ CO₂ อย่างไร? | เปรียบเทียบ baseline และ emission factors; เป็น estimate |
| ข้อมูลมาจากไหน? | Synthetic data ก่อน และข้อมูลจริงเมื่อได้รับอนุญาต |
| ขอบเขตกว้างไปไหม? | จำกัด 3 strategies, 1 confirmed booking, manual status |
| Demo อะไร? | End-to-end trip/request/match/compare/book/track/impact |

## 16. Roadmap and approval gates
Phase 0 Proposal & Feasibility (approved); Phase 1 Requirement Analysis (approved); Phase 2 OOAD & UML (approved); Phase 3 Database & Architecture (approved); Phase 4 Core Backend (authorized; milestone 4.0 gate); Phase 5 Matching Engine; Phase 6 Frontend; Phase 7 Integration & Testing; Phase 8 Performance Evaluation; Phase 9 Deployment & Documentation; Phase 10 Final Report & Presentation. Do not start the next phase without approval. No implementation or experiments claimed complete.

Milestone 4.0 technical contracts: see [12-PHASE4-CONTRACTS.md](12-PHASE4-CONTRACTS.md); approval and actual verification status: see [11-DECISIONS.md](11-DECISIONS.md) and [../PROGRESS.md](../PROGRESS.md).
