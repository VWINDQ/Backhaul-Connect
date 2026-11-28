"""Generate standalone review mockups; no backend requests or production app."""
from pathlib import Path

ROOT = Path(__file__).resolve().parent
CSS = """:root{--navy:#10263c;--teal:#087568;--ink:#10263c;--muted:#526277;--border:#d8e0e8;--bg:#f5f7fa}*{box-sizing:border-box}body{margin:0;font-family:'Noto Sans Thai','Leelawadee UI',Tahoma,sans-serif;color:var(--ink);background:var(--bg);font-size:16px;line-height:1.65}a{color:inherit;text-decoration:none}a:focus-visible,button:focus-visible,input:focus-visible,select:focus-visible,summary:focus-visible{outline:3px solid #1d4ed8;outline-offset:3px}.skip{position:absolute;left:16px;top:-80px;background:white;padding:12px;z-index:5}.skip:focus{top:8px}.review{background:#e9eef3;color:#34465a;font-size:12px;padding:8px 24px;text-align:center}.shell>div{min-width:0}.shell{display:grid;grid-template-columns:240px minmax(0,1fr);min-height:calc(100vh - 36px)}aside{background:var(--navy);color:#c1cfdb;padding:32px 20px;display:flex;flex-direction:column;gap:32px}.brand{color:white;font-size:20px;line-height:1.3;font-weight:600}.brand small{font-size:12px;color:#a6bdcd;font-weight:400;display:block;margin-top:8px}.brandmark{display:inline-block;width:24px;height:12px;border-block:2px solid #75c6b8;margin-right:8px;transform:skew(-24deg)}nav{display:grid;gap:8px}nav a,nav span{padding:12px 16px;border-radius:8px;font-size:14px}nav a.active{background:#203f54;color:white;border-left:3px solid #75c6b8}nav a:hover{background:#203f54}.aside-note{margin-top:auto;font-size:12px;color:#a6bdcd;border-top:1px solid #416073;padding-top:20px}header{height:64px;background:white;border-bottom:1px solid var(--border);display:flex;align-items:center;justify-content:space-between;padding:0 32px;font-size:14px}header span{color:var(--muted)}main{padding:32px;max-width:1504px;margin:auto}h1{font-size:28px;line-height:1.4;font-weight:600;margin:4px 0 8px}h2{font-size:20px;font-weight:500;margin:0 0 16px}h3{font-size:16px;font-weight:500;margin:0 0 8px}p{margin:0 0 16px}.muted,small{color:var(--muted)}small{font-size:13px}.eyebrow{font-size:13px;color:var(--muted)}.pagehead{display:flex;justify-content:space-between;align-items:center;gap:24px;margin-bottom:32px}.pagehead p{margin:0;color:var(--muted);font-size:14px}.btn{display:inline-flex;justify-content:center;align-items:center;min-height:44px;padding:8px 20px;background:var(--teal);color:white;border-radius:8px;font-size:14px;border:1px solid var(--teal);font-family:inherit;white-space:nowrap}.btn.secondary{background:white;color:var(--ink);border-color:#728196}.btn:disabled{background:#edf1f4;color:#526277;border-color:#b9c5cf;cursor:not-allowed}.textlink{color:var(--teal);text-decoration:underline;text-underline-offset:4px;font-size:14px}.stats{display:grid;grid-template-columns:repeat(3,1fr);background:white;border:1px solid var(--border);border-radius:12px;margin-bottom:24px}.stat{padding:24px}.stat+.stat{border-left:1px solid var(--border)}.stat .number{font-size:32px;line-height:1.4;font-variant-numeric:tabular-nums;font-weight:500}.stat .label{font-size:14px;color:var(--muted)}.grid{display:grid;grid-template-columns:minmax(0,1.8fr) minmax(280px,1fr);gap:24px}.card{background:white;border:1px solid var(--border);border-radius:12px;padding:24px;margin-bottom:24px}.sectionhead{display:flex;justify-content:space-between;align-items:center;gap:16px;margin-bottom:16px}.sectionhead h2{margin:0}.badge{display:inline-flex;align-items:center;gap:8px;font-size:12px;border-radius:4px;padding:4px 8px;white-space:nowrap;background:#dbEafe;color:#1e40af}.badge.open{background:#dcfce7;color:#166534}.badge.pending{background:#fef9c3;color:#854d0e}.badge.neutral{background:#edf1f4;color:#526277}.route{display:flex;align-items:center;gap:12px;font-size:18px;font-weight:500;margin:8px 0}.route i{display:block;min-width:40px;height:2px;background:#b1bfca;position:relative}.route i:before,.route i:after{content:'';position:absolute;top:-3px;width:8px;height:8px;border-radius:50%;background:var(--teal)}.route i:after{right:0;background:white;border:2px solid var(--teal)}.request{padding:20px 0;border-top:1px solid var(--border)}.request:first-of-type{border-top:0}.row{display:flex;justify-content:space-between;align-items:center;gap:16px}.meta{display:flex;gap:24px;flex-wrap:wrap;font-size:14px;color:var(--muted);margin:12px 0}.divider{border:0;border-top:1px solid var(--border);margin:20px 0}.notice{padding:16px 20px;background:#edf3f4;border-left:3px solid var(--teal);border-radius:4px;font-size:14px;margin-bottom:24px}.notice.warning{background:#fffbea;border-color:#a16a13}.track{display:grid;gap:24px;margin:24px 0;padding-left:28px;border-left:2px solid #d8e0e8}.track div{position:relative}.track div:before{content:'';position:absolute;left:-35px;top:8px;width:12px;height:12px;border:2px solid #8b9cab;border-radius:50%;background:white}.track .done:before{background:var(--teal);border-color:var(--teal)}.track b{font-size:14px;font-weight:500}.track small{display:block}.stephead{display:flex;gap:12px;align-items:center;margin-bottom:16px;font-size:14px}.stepnum{width:28px;height:28px;border-radius:50%;background:#eaf3f1;color:var(--teal);display:grid;place-items:center}.fields{display:grid;grid-template-columns:1fr 1fr;gap:20px}.full{grid-column:1/-1}label{display:block;font-size:14px;margin-bottom:8px}input,select{width:100%;border:1px solid #728196;border-radius:8px;min-height:44px;padding:10px 12px;background:white;color:var(--ink);font:inherit;font-size:14px}.check{display:flex;align-items:start;gap:12px;font-size:14px;margin:12px 0}.check input{width:20px;min-height:20px;margin-top:4px}.tabs{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:24px}.tabs span,.tabs a{padding:8px 16px;border:1px solid var(--border);background:white;border-radius:8px;font-size:14px;min-height:44px}.tabs .selected{background:#e7f2ef;border-color:var(--teal);color:#065f55}.score{font-size:32px;color:var(--teal);font-weight:500;font-variant-numeric:tabular-nums;white-space:nowrap}.score small{font-size:14px}.match{border-left:4px solid #a2b8bc}.match.best{border-left-color:var(--teal)}.facts{display:grid;grid-template-columns:repeat(3,1fr);gap:16px;padding:16px 0}.facts span{display:block;font-size:13px;color:var(--muted)}.facts b{font-weight:500;font-variant-numeric:tabular-nums}.breakdown{width:100%;border-collapse:collapse;font-size:14px;margin-top:12px}.breakdown td,.breakdown th{text-align:left;padding:8px;border-bottom:1px solid var(--border);font-weight:400}.breakdown th{color:var(--muted)}summary{font-size:14px;cursor:pointer;color:var(--teal)}.metricrow{display:flex;justify-content:space-between;gap:16px;padding:12px 0;border-bottom:1px solid var(--border);font-size:14px}.metricrow b{font-weight:500;text-align:right}.price{font-size:32px;font-weight:500;font-variant-numeric:tabular-nums}.privacy{min-height:280px;background:#f1f4f5;border:1px solid var(--border);border-radius:8px;padding:32px;display:flex;align-items:center;justify-content:center;text-align:center}.privacy .area{border:2px dashed #728196;padding:24px;border-radius:8px;max-width:340px}.foot{font-size:12px;color:var(--muted);margin-top:32px}.flow{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:24px}.flow a{font-size:12px;padding:8px 12px;border-radius:4px;background:white;border:1px solid var(--border);min-height:36px}.flow a.current{color:#065f55;border-color:var(--teal)}.mobilemenu{display:none}.readonly{font-size:12px;margin-top:12px;color:var(--muted)}@media(min-width:1600px){main{padding:40px}}@media(max-width:1023px){.shell{grid-template-columns:minmax(0,1fr)}aside{display:none}.mobilemenu{display:block}header{padding:0 24px}main{padding:24px}.grid{grid-template-columns:1fr}.stats{margin-bottom:24px}.card{margin-bottom:20px}}@media(max-width:599px){.review{padding:8px 16px;font-size:11px}header{height:56px;padding:0 16px}header span{font-size:12px}main{padding:24px 16px}h1{font-size:24px}.pagehead{display:block;margin-bottom:24px}.pagehead .btn{margin-top:16px;width:100%}.stats{grid-template-columns:1fr}.stat{padding:16px;display:flex;justify-content:space-between;align-items:center}.stat+.stat{border-left:0;border-top:1px solid var(--border)}.stat .number{font-size:28px}.stat small{display:none}.card{padding:16px}.fields{grid-template-columns:1fr}.facts{grid-template-columns:1fr 1fr}.row{flex-wrap:wrap}header{gap:8px}header a{min-width:0;font-size:12px}header span{white-space:normal}header>span{max-width:100px;text-align:right}.review{overflow-wrap:anywhere}.sectionhead>*{min-width:0}.route{font-size:16px}.meta{gap:8px 16px}.score{font-size:28px}.privacy{padding:16px;min-height:240px}.sectionhead{align-items:start;flex-wrap:wrap}.btn{white-space:normal}.flow{gap:4px}.flow a{padding:8px;font-size:11px}.foot{margin-top:24px}.request .btn{width:100%;margin-top:12px}}
"""
# Dispatch-inspired palette and shared alignment for the review screens.
CSS += """
:root {
  --navy: #171714;
  --teal: #745400;
  --ink: #191914;
  --muted: #58574d;
  --border: #d9d6ca;
  --bg: #f3f2ec;
  --yellow: #ffcf24;
}
.review { background: #292921; color: #fff; }
aside { color: #e8e5db; border-inline-end: 4px solid var(--yellow); }
.brand small, .aside-note { color: #cfccbf; }
.brandmark { border-color: var(--yellow); }
nav a.active, nav a:hover { background: #343127; border-color: var(--yellow); }
header { font-weight: 600; }
main { margin-inline: auto; }
.pagehead { align-items: center; margin-bottom: 24px; }
h1 { margin: 0; line-height: 1.45; }
.btn, .btn.secondary { background: var(--yellow); color: var(--ink); border-color: #ad8100; font-weight: 600; }
.btn[href]:hover { background: #ffdf62; }
.flow a.current, .tabs .selected { background: #fff2b4; border-color: #aa8000; color: #3d2c00; }
.stats { border-top: 4px solid var(--yellow); }
.stat { display: flex; justify-content: space-between; align-items: center; gap: 16px; }
.stat .number { flex: none; }
.grid { align-items: start; }
.card { overflow-wrap: anywhere; }
.sectionhead { align-items: baseline; }
.stephead h2 { margin: 0; }
.stepnum { background: #fff2b4; color: #3d2c00; flex: none; }
.request .meta { margin: 8px 0 12px; }
.match.best { border-left-color: #b08300; }
.notice { background: #fff6d2; border-color: #a37700; }
.privacy { background: #eeece3; }
.badge.pending { background: #fff0a2; color: #533900; }
.track .done:before, .route i:before { background: #b38300; border-color: #745400; }
@media (max-width: 599px) {
  .stat .label { min-width: 0; }
  .pagehead .btn { margin-top: 12px; }
}
"""
PAGES = [
    ('dashboard','ภาพรวมผู้ส่งสินค้า','PG-09'),
    ('request','สร้างคำร้องขนส่ง','PG-10'),
    ('matches','เที่ยวรถที่เหมาะกับสินค้า','PG-11'),
    ('route','ตรวจสอบก่อนส่งคำขอจอง','PG-12'),
    ('tracking','ติดตามการขนส่ง','PG-14'),
]
def route(a='ลำพูน',b='กรุงเทพฯ'):
    return f'<div class="route"><span>{a}</span><i aria-hidden="true"></i><span>{b}</span></div>'
def button(text,href):
    return f'<a class="btn" href="{href}.html">{text}</a>'
def field(label,value='',kind='text',full=False):
    ident='f'+str(field.count); field.count+=1
    editable_time = kind == "datetime-local"
    readonly = "" if editable_time else " readonly"
    return f'<div class="{"full" if full else ""}"><label for="{ident}">{label}</label><input id="{ident}" type="{kind}" value="{value}"{readonly}></div>'
field.count=0

dashboard='''<section class="stats" aria-label="ข้อมูลตัวอย่างเพื่อ review"><div class="stat"><div><div class="label">คำร้องที่เปิดรับรถ</div><small>พร้อมค้นหาเที่ยวรถ</small></div><div class="number">2</div></div><div class="stat"><div><div class="label">การจองที่กำลังดำเนินการ</div><small>ดูสถานะจากผู้ขนส่ง</small></div><div class="number">1</div></div><div class="stat"><div><div class="label">ขนส่งสำเร็จ</div><small>ข้อมูลตัวอย่าง ไม่ใช่ผลทดลอง</small></div><div class="number">6</div></div></section><div class="grid"><section class="card"><div class="sectionhead"><h2>คำร้องของฉัน</h2><span class="muted">2 รายการตัวอย่าง</span></div>'''
dashboard+=f'''<article class="request"><div class="row"><small>REQ-042 · สินค้าเกษตร</small><span class="badge open">เปิดรับรถ</span></div>{route()}<h3>ลำไยบรรจุกล่อง</h3><div class="meta"><span>300.000 kg / 1.200 m³</span><span>งบ 2,500.00 THB</span></div><div class="row"><small>รับ 10 ธ.ค. 2026 · 08:00–11:00 น.</small>{button('ดูเที่ยวรถที่เหมาะสม','matches')}</div></article><article class="request"><div class="row"><small>REQ-043 · สินค้าทั่วไป</small><span class="badge open">เปิดรับรถ</span></div>{route('นครสวรรค์','นนทบุรี')}<h3>กล่องบรรจุภัณฑ์</h3><div class="meta"><span>120.000 kg / 0.800 m³</span><span>งบ 1,200.00 THB</span></div><small>รับ 12 ธ.ค. 2026 · 09:00–12:00 น.</small></article></section><div><section class="card"><div class="sectionhead"><h2>งานที่กำลังขนส่ง</h2><span class="badge">กำลังนำส่ง</span></div><small>BK-038 · ตัวอย่างอีกงาน</small>{route('พิษณุโลก','ปทุมธานี')}<div class="track"><div class="done"><b>ผู้ขนส่งรับสินค้าแล้ว</b><small>28 พ.ย. 2026 · 09:00 น.</small></div><div class="done"><b>กำลังนำส่ง</b><small>ผู้ขนส่งอัปเดตด้วยตนเอง</small></div></div><a class="textlink" href="tracking.html">เปิดแบบหน้าติดตาม →</a></section><section class="card"><h3>ก่อนส่งคำขอจอง</h3><p class="muted">ตรวจจุดรับส่ง เวลา และราคาประมาณการ การส่งคำขอยังไม่ใช่การยืนยันจากผู้ขนส่ง</p><small>เวลาในทุกหน้าคือ Asia/Bangkok</small></section></div></div>'''

PROVINCES = """กระบี่ กรุงเทพมหานคร กาญจนบุรี กาฬสินธุ์ กำแพงเพชร ขอนแก่น จันทบุรี ฉะเชิงเทรา ชลบุรี ชัยนาท ชัยภูมิ ชุมพร เชียงราย เชียงใหม่ ตรัง ตราด ตาก นครนายก นครปฐม นครพนม นครราชสีมา นครศรีธรรมราช นครสวรรค์ นนทบุรี นราธิวาส น่าน บึงกาฬ บุรีรัมย์ ปทุมธานี ประจวบคีรีขันธ์ ปราจีนบุรี ปัตตานี พระนครศรีอยุธยา พะเยา พังงา พัทลุง พิจิตร พิษณุโลก เพชรบุรี เพชรบูรณ์ แพร่ ภูเก็ต มหาสารคาม มุกดาหาร แม่ฮ่องสอน ยโสธร ยะลา ร้อยเอ็ด ระนอง ระยอง ราชบุรี ลพบุรี ลำปาง ลำพูน เลย ศรีสะเกษ สกลนคร สงขลา สตูล สมุทรปราการ สมุทรสงคราม สมุทรสาคร สระแก้ว สระบุรี สิงห์บุรี สุโขทัย สุพรรณบุรี สุราษฎร์ธานี สุรินทร์ หนองคาย หนองบัวลำภู อ่างทอง อำนาจเจริญ อุดรธานี อุตรดิตถ์ อุทัยธานี อุบลราชธานี""".split()
assert len(set(PROVINCES)) == 77

def location_fields(key, label, province, latitude, longitude):
    options = ''.join(
        f'<option{" selected" if name == province else ""}>{name}</option>'
        for name in PROVINCES
    )
    return f"""<fieldset class="location-fields" data-location="{key}">
      <legend>{label}</legend>
      <div class="fields">
        <label>ชื่อ{label}<input type="text" value="{label}สินค้าตัวอย่าง {province}"></label>
        <label>จังหวัด<select data-province>{options}</select></label>
        <label>ละติจูด<input data-latitude type="number" inputmode="decimal" min="-90" max="90" step="0.000001" value="{latitude}"></label>
        <label>ลองจิจูด<input data-longitude type="number" inputmode="decimal" min="-180" max="180" step="0.000001" value="{longitude}"></label>
      </div>
      <button class="btn secondary map-trigger" type="button" data-open-map>เลือก{label}บนแผนที่</button>
    </fieldset>"""

map_picker = """<dialog class="location-dialog" aria-labelledby="location-map-title">
  <div class="sectionhead"><h2 id="location-map-title">เลือกพิกัดบนแผนที่</h2></div>
  <p>แตะบนแผนที่เพื่อปักหมุด แล้วกดยืนยันพิกัด</p>
  <div class="location-map"></div>
  <p data-map-status role="status"></p>
  <div class="row">
    <button type="button" class="btn secondary" data-close-map>ยกเลิก</button>
    <button type="button" class="btn" data-confirm-map disabled>ยืนยันพิกัด</button>
  </div>
</dialog>"""

request='<div class="grid"><div><section class="card"><div class="stephead"><span class="stepnum">1</span><h2>ข้อมูลสินค้า</h2></div><div class="fields">'+field('ชื่อสินค้า','ลำไยบรรจุกล่อง',full=True)+field('ประเภทสินค้า','สินค้าเกษตร')+field('น้ำหนัก (kg)','300.000')+field('ปริมาตร (m³)','1.200')+'</div><div class="check"><input type="checkbox" checked disabled aria-label="ไม่ใช่สินค้าอันตราย"><span>ไม่ใช่สินค้าอันตราย</span></div><div class="check"><input type="checkbox" checked disabled aria-label="ไม่ต้องควบคุมอุณหภูมิ"><span>ไม่ต้องควบคุมอุณหภูมิระหว่างขนส่ง</span></div></section><section class="card"><div class="stephead"><span class="stepnum">2</span><h2>จุดรับและส่งสินค้า</h2></div><div class="fields">'+location_fields('pickup','จุดรับ','ลำพูน','18.570000','99.010000')+location_fields('dropoff','จุดส่ง','กรุงเทพมหานคร','13.750000','100.500000')+'</div><p class="readonly">เลือกจังหวัดแยกจากพิกัด โปรดตรวจว่าหมุดอยู่ในจังหวัดที่เลือก</p>'+map_picker+'</section><section class="card"><div class="stephead"><span class="stepnum">3</span><h2>เวลาและงบประมาณ</h2></div><div class="fields">'+field('รับได้เร็วที่สุด · Bangkok','2026-12-10T08:00',kind='datetime-local')+field('รับได้ช้าที่สุด · Bangkok','2026-12-10T11:00',kind='datetime-local')+field('ส่งเสร็จภายใน · Bangkok','2026-12-10T21:00',kind='datetime-local',full=True)+field('งบสูงสุด (THB)','2500.00')+field('อ้อมได้ไม่เกิน (km)','50.000')+'</div></section></div><div><section class="card"><h2>สรุปคำร้อง</h2><div class="route"><span data-province-summary="pickup">ลำพูน</span><i aria-hidden="true"></i><span data-province-summary="dropoff">กรุงเทพฯ</span></div><div class="metricrow"><span>สินค้า</span><b>300.000 kg<br>1.200 m³</b></div><div class="metricrow"><span>งบสูงสุด</span><b>2,500.00 THB</b></div><p class="readonly">เปลี่ยนข้อมูลเพื่อทดลองได้ แบบนี้ยังไม่บันทึกข้อมูล</p><button class="btn" disabled>บันทึกคำร้อง · ยังไม่เชื่อม API</button><hr class="divider"><a class="textlink" href="matches.html">ดูแบบหน้าผลจับคู่ →</a></section></div></div>'

def match(rank,typ,score,cost,detour,cap,best=False):
    return f'''<article class="card match {'best' if best else ''}"><div class="row"><div><small>อันดับ {rank} · TRIP-{100+rank} · FIXTURE</small><h2>{typ}</h2></div><div class="score">{score}<small> / 100</small></div></div><div class="facts"><div><span>ราคาประมาณการ</span><b>{cost} THB</b></div><div><span>ระยะอ้อม</span><b>{detour} km</b></div><div><span>พื้นที่ว่าง</span><b>{cap}</b></div></div><div class="meta"><span>เริ่มรับ 08:30 น.</span><span>ส่งเสร็จประมาณ 18:45 น.</span></div><details {'open' if best else ''}><summary>ทำไมจึงได้คะแนนนี้</summary><table class="breakdown"><caption>ตัวอย่างการอธิบาย Balanced score</caption><tr><th>ปัจจัย</th><th>คะแนนย่อย</th><th>น้ำหนัก</th></tr><tr><td>ระยะอ้อม</td><td>0.9000</td><td>45%</td></tr><tr><td>ราคาเทียบงบ</td><td>0.2800</td><td>35%</td></tr><tr><td>สัดส่วนพื้นที่ว่างที่ใช้</td><td>0.5000</td><td>20%</td></tr></table><p class="readonly">ตัวหารระยะอ้อม 50.000 km · อธิบายจากค่าตัวอย่าง ไม่ใช่ผล API</p></details><hr class="divider"><div class="row"><small>คะแนนความเหมาะสม ไม่ใช่โอกาสสำเร็จ</small>{button('ตรวจเส้นทางและราคา','route')}</div></article>'''
matches='<div class="notice">คำร้อง REQ-042 · ลำไย 300.000 kg / 1.200 m³ · ลำพูน → กรุงเทพฯ · งบ 2,500.00 THB</div><div class="tabs" aria-label="ตัวอย่าง strategy selector"><span class="selected">Balanced · สมดุล</span><span>Distance · อ้อมน้อย</span><span>Cost · ราคาต่ำ</span></div><div class="notice warning">แบบ partial state: ประเมิน 4 เที่ยว · ผ่านเงื่อนไข 2 เที่ยว · ข้อมูลเส้นทางไม่พร้อม 1 เที่ยว<br>ผลที่แสดงยังไม่ครอบคลุมเที่ยวที่คำนวณเส้นทางไม่ได้ · ข้อมูลทั้งหมดเป็น FIXTURE</div><div class="grid"><div>'+match(1,'รถบรรทุกทั่วไป','60.30','1,800.00','5.000','600 kg / 2.4 m³',True)+'''<article class="card match"><div class="row"><div><small>อันดับ 2 · TRIP-102 · FIXTURE</small><h2>รถกระบะ</h2></div><div class="score">56.40<small> / 100</small></div></div><div class="facts"><div><span>ราคาประมาณการ</span><b>1,900.00 THB</b></div><div><span>ระยะอ้อม</span><b>10.000 km</b></div><div><span>พื้นที่ว่าง</span><b>500 kg / 2.0 m³</b></div></div><small>ตัวอย่างการจัดลำดับเพื่อ review layout</small></article></div><section class="card" style="align-self:start"><h2>อ่านคะแนนอย่างไร</h2><p>ทุกเที่ยวที่แสดงต้องผ่านข้อจำกัดสินค้า ความจุ เวลา ระยะอ้อม และงบประมาณก่อน</p><div class="metricrow"><span>ระยะอ้อม</span><b>45%</b></div><div class="metricrow"><span>ค่าใช้จ่าย</span><b>35%</b></div><div class="metricrow"><span>พื้นที่ว่างที่ใช้</span><b>20%</b></div><p class="readonly">ระบบจริงเรียงจากค่าความละเอียดเต็มของ server ไม่มีการเรียงใหม่จากคะแนนที่ปัดแสดงผล</p><hr class="divider"><small>ไม่แสดงทะเบียนรถ โทรศัพท์ หรือตำแหน่งละเอียดของผู้ขนส่งก่อนยืนยัน</small></section></div>'''

routepage='<div class="notice">REQ-042 / TRIP-101 · Balanced · ข้อมูล FIXTURE สำหรับ review · ไม่ใช่ราคาเสนอจริง</div><div class="grid"><div><section class="card"><div class="sectionhead"><h2>เส้นทางและความเป็นส่วนตัว</h2><span class="badge neutral">ก่อนยืนยันการจอง</span></div><div class="privacy"><div class="area"><h3>ยังไม่แสดงเส้นทางละเอียด</h3><p>ตำแหน่งผู้ขนส่งเป็นพื้นที่โดยประมาณ และ geometry เป็น null ก่อน accept</p><small>ไม่สร้างเส้นทางหรือระยะทางทดแทน</small></div></div><p class="readonly">พื้นที่นี้เป็น privacy-state component ไม่ใช่แผนที่จริง ไม่มีการโหลด map tiles</p><hr class="divider"><h3>ลำดับจุดรับส่ง</h3><div class="track"><div><b>พื้นที่ต้นทางผู้ขนส่ง · โดยประมาณ</b></div><div><b>จุดรับสินค้าของคุณ · ลำพูน</b></div><div><b>จุดส่งสินค้าของคุณ · กรุงเทพฯ</b></div><div><b>พื้นที่ปลายทางผู้ขนส่ง · โดยประมาณ</b></div></div></section><section class="card"><h2>เวลาโดยประมาณ</h2><div class="metricrow"><span>เริ่มรับสินค้า</span><b>10 ธ.ค. 2026 · 08:30 น.</b></div><div class="metricrow"><span>ขนถ่ายเสร็จที่จุดส่ง</span><b>10 ธ.ค. 2026 · 18:45 น.</b></div><p class="readonly">เวลา Asia/Bangkok · ตัวอย่างการแสดงผล ไม่มี live routing ในต้นแบบนี้</p></section></div><div><section class="card"><h2>ราคาประมาณการ</h2><div class="price">1,800.00 <small>THB</small></div><div class="metricrow"><span>ราคาเริ่มต้น</span><b>1,700.00 THB</b></div><div class="metricrow"><span>ระยะอ้อม</span><b>5.000 km</b></div><div class="metricrow"><span>ราคาต่อระยะอ้อม</span><b>20.00 THB/km</b></div><div class="metricrow"><span>ระยะเดิม / ระยะใหม่</span><b>700.000 / 705.000 km</b></div><p class="readonly">ตัวอย่าง 1,700.00 + (5.000 × 20.00) = 1,800.00 THB</p><hr class="divider"><span class="badge pending">ตัวอย่าง quote มีอายุ 10 นาที</span><p class="readonly">ระบบจริงแสดงเวลาหมดอายุจาก server และขอราคาใหม่เมื่อหมดอายุ</p><button class="btn" disabled>ส่งคำขอจอง · ยังไม่เชื่อม API</button><p class="readonly">การส่งคำขอยังไม่สำรองความจุ ต้องรอผู้ขนส่งยืนยัน ไม่มีการชำระเงินใน MVP</p></section></div></div>'

tracking='<div class="notice">ตัวอย่างอีกงาน BK-038 · ผู้ขนส่งอัปเดตสถานะด้วยตนเอง ไม่มี live GPS</div><div class="grid"><section class="card"><div class="sectionhead"><h2>สถานะการขนส่ง</h2><span class="badge">กำลังนำส่ง</span></div>'+route('พิษณุโลก','ปทุมธานี')+'<p class="muted">สินค้าทั่วไป · 180.000 kg / 0.900 m³</p><div class="track"><div class="done"><b>ส่งคำขอจองแล้ว</b><small>27 พ.ย. 2026 · 14:00 น. · ผู้ส่งสินค้า</small></div><div class="done"><b>ผู้ขนส่งยืนยันรับงาน</b><small>27 พ.ย. 2026 · 14:20 น. · ผู้ขนส่ง</small></div><div class="done"><b>รับสินค้าแล้ว</b><small>28 พ.ย. 2026 · 09:00 น. · ผู้ขนส่ง</small></div><div class="done"><b>กำลังนำส่ง</b><small>28 พ.ย. 2026 · 09:20 น. · ผู้ขนส่ง</small></div><div><b>ส่งมอบสำเร็จ · ยังไม่ถึงขั้นตอน</b><small>ขั้นตอนในอนาคต ไม่ใช่ audit event</small></div></div><small>ประวัติเรียงตาม event ID จาก server · เวลา Asia/Bangkok</small></section><div><section class="card"><h2>ข้อมูลการจอง</h2><div class="metricrow"><span>สถานะ</span><b>IN_TRANSIT</b></div><div class="metricrow"><span>การอัปเดต</span><b>ด้วยตนเอง</b></div><p class="readonly">หลังรับสินค้าแล้วไม่สามารถยกเลิกผ่านระบบได้</p></section><section class="card"><h2>ข้อมูลติดต่อ</h2><p>แสดงชื่อและโทรศัพท์เฉพาะคู่สัญญาที่ได้รับอนุญาตในงานที่กำลังดำเนินการ</p><small>ต้นแบบนี้ไม่ใส่ข้อมูลส่วนบุคคล เมื่อจบงานต้องล้าง contacts ตาม BookingView</small></section></div></div>'

review_css = (ROOT / "review.css").read_text(encoding="utf-8-sig")
review_js = (ROOT / "review.js").read_text(encoding="utf-8-sig")
CONTENTS=[dashboard,request,matches,routepage,tracking]
def page_content(slug, title, content):
    action = button('สร้างคำร้องขนส่ง', 'request') if slug == 'dashboard' else ''
    return f'<div class="pagehead"><div><h1 tabindex="-1">{title}</h1></div>{action}</div>{content}'

menu_paths = {
    'dashboard': '<rect x="3" y="3" width="7" height="7" rx="1.2"/><rect x="14" y="3" width="7" height="7" rx="1.2"/><rect x="3" y="14" width="7" height="7" rx="1.2"/><rect x="14" y="14" width="7" height="7" rx="1.2"/>',
    'request': '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v4a2 2 0 0 0 2 2h4M9 14h6m-3-3v6"/>',
    'matches': '<path d="M2 17V6h13v11m0-9h3l4 4v5h-2m-13 0h9m-14 0h1"/><circle cx="5" cy="18" r="2"/><circle cx="18" cy="18" r="2"/>',
    'route': '<path d="M9 14c0 2-3.5 5.5-3.5 5.5S2 16 2 14a3.5 3.5 0 0 1 7 0ZM22 6c0 2-3.5 5.5-3.5 5.5S15 8 15 6a3.5 3.5 0 0 1 7 0ZM5.5 19.5c3-5 10-2 13-8"/><circle cx="5.5" cy="14" r=".7"/><circle cx="18.5" cy="6" r=".7"/>',
    'tracking': '<circle cx="12" cy="12" r="9"/><path d="M12 3a9 9 0 0 1 9 9" stroke-width="3"/><path d="M12 7v5l4 3"/>',
}

def menu_icon(slug):
    return '<svg class="menu-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">' + menu_paths[slug] + '</svg>'

local_templates = ''.join(
    f'<template id="local-{slug}" data-title="{title}" data-pg="{pg}">{page_content(slug, title, content)}</template>'
    for (slug, title, pg), content in zip(PAGES, CONTENTS)
)
compact_labels = {
    'dashboard': 'ภาพรวม',
    'request': 'คำร้อง',
    'matches': 'เที่ยวรถ',
    'route': 'เส้นทาง',
    'tracking': 'ติดตาม',
}
for (slug,title,pg),content in zip(PAGES,CONTENTS):
    flow = ''.join(
        f'<a href="{s}.html" class="{"current" if s == slug else ""}"'
        + (' aria-current="page"' if s == slug else '')
        + f'>{menu_icon(s)}'
        + f'<span>{compact_labels[s]}</span></a>'
        for s, _, _ in PAGES
    )
    nav=''.join(f'<a href="{s}.html" class="{"active" if s==slug else ""}">{menu_icon(s)}<span>{compact_labels[s]}</span></a>' for s,t,_ in PAGES)
    html=f'''<!doctype html><html lang="th"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="color-scheme" content="light"><title>{title} · Backhaul Connect Design Review</title><link rel="stylesheet" href="leaflet.css"><style>{CSS}</style><style>{review_css}</style></head><body><a class="skip" href="#main">ข้ามไปเนื้อหา</a><div class="review">ต้นแบบ UX/UI สำหรับ review · ข้อมูลทั้งหมดเป็นตัวอย่าง · ไม่เชื่อม API และไม่บันทึกการจอง</div><div class="shell"><aside><a href="dashboard.html" class="brand"><span class="sidebar-logo"><img class="brand-logo" src="backhaul-connect-logo.png" alt="Backhaul Connect" width="2176" height="736"><img class="brand-logo" src="backhaul-connect-logo.png" alt="" aria-hidden="true" width="2176" height="736"></span><small>พื้นที่ทำงานผู้ส่งสินค้า</small></a><nav aria-label="หน้าในต้นแบบ">{nav}</nav><div class="aside-note">Design preparation<br>Shipper flow · 28 Nov 2026<br>Desktop / Tablet / Mobile</div></aside><div><header><a class="header-brand" href="dashboard.html"><img class="brand-logo" src="backhaul-connect-logo.png" alt="Backhaul Connect" width="2176" height="736"><span>ผู้ส่งสินค้า</span></a><span id="review-page">Design review · {pg}</span></header><nav class="flow" aria-label="เมนูผู้ส่งสินค้า">{flow}</nav><main id="main"><div id="page-content">{page_content(slug, title, content)}</div><footer class="foot">แบบออกแบบเท่านั้น · ตัวเลข วันที่ และรายการเป็น synthetic fixtures ไม่ใช่ผล API/ทดลอง<br>Design method: unslop by <a class="textlink" href="https://github.com/heydamir/unslop">Damir Sokolovsky (@heydamir)</a> · CC BY 4.0</footer></main></div></div>{local_templates}<script src="leaflet.js"></script><script>{review_js}</script></body></html>'''
    (ROOT/f'{slug}.html').write_text(html,encoding='utf-8')
print('Generated 5 standalone design review pages')
