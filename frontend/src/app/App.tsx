import { Route, Routes, Link } from 'react-router';
import { ArrowDownRight, MapPin, Truck } from 'lucide-react';
import { AccountArea, Authentication } from '../features/auth/Account';

export function App() {
  return (
    <>
      <a className="skip" href="#main">ข้ามไปยังเนื้อหา</a>
      <header className="masthead">
        <Link to="/" className="brand"><Truck size={22} aria-hidden="true" /> Backhaul Connect</Link>
        <nav aria-label="หลัก"><Link to="/login">เข้าสู่ระบบ</Link><Link to="/register">สมัครสมาชิก</Link></nav>
      </header>
      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/login" element={<Authentication key="login" flow="login" />} />
        <Route path="/register" element={<Authentication key="register" flow="register" />} />
        <Route path="/profile" element={<AccountArea />} />
        <Route path="/carrier" element={<AccountArea role="CARRIER" />} />
        <Route path="/shipper" element={<AccountArea role="SHIPPER" />} />
        <Route path="/admin" element={<AccountArea role="ADMINISTRATOR" />} />
        <Route path="*" element={<main id="main" className="container"><h1>ไม่พบหน้านี้</h1><Link to="/">กลับหน้าแรก</Link></main>} />
      </Routes>
    </>
  );
}

function Landing() {
  return (
    <main id="main">
      <section className="container hero">
        <div>
          <p className="eyebrow">การขนส่งเที่ยวกลับ</p>
          <h1>พื้นที่ว่างบนรถเที่ยวกลับ<br />ไปต่อกับสินค้าของคุณ</h1>
          <p>เชื่อมผู้ส่งสินค้ากับผู้ขนส่งที่มีพื้นที่เหลือในเที่ยวกลับ เปรียบเทียบเวลา ระยะอ้อม และราคาประมาณการก่อนส่งคำขอจอง</p>
          <a className="primary" href="#workflow">ดูวิธีทำงาน <ArrowDownRight size={18} aria-hidden="true" /></a>
        </div>
        <div className="route-card" aria-label="ภาพประกอบลำดับการจับคู่">
          <div><MapPin aria-hidden="true" /> งานขนส่งที่ต้องการรถ</div>
          <div><Truck aria-hidden="true" /> เที่ยวกลับที่มีพื้นที่ว่าง</div>
          <div><MapPin aria-hidden="true" /> จุดหมายของสินค้า</div>
        </div>
      </section>
      <section className="container workflow" id="workflow">
        <h2>จากคำร้องถึงการยืนยัน</h2>
        <ol>
          <li><strong>ระบุงานขนส่ง</strong><p>เลือกจุดรับและส่ง กำหนดปริมาณสินค้า เวลา และงบประมาณ</p></li>
          <li><strong>เทียบเที่ยวรถ</strong><p>ดูเที่ยวที่ผ่านเงื่อนไขและเหตุผลของคะแนนจากระบบ</p></li>
          <li><strong>รอผู้ขนส่งยืนยัน</strong><p>ตรวจราคาและส่งคำขอ จากนั้นติดตามสถานะที่ผู้ขนส่งอัปเดต</p></li>
        </ol>
      </section>
      <section className="container workflow">
        <h2>เริ่มต้นตามบทบาทของคุณ</h2>
        <div className="onboarding">
          <article><h3>ผู้ส่งสินค้า</h3><p>เทียบเที่ยวรถตามเวลา งบ และพื้นที่บรรทุก แล้วติดตามงานหลังยืนยัน</p><Link className="primary" to="/register?role=shipper">สมัครเป็นผู้ส่งสินค้า</Link></article>
          <article><h3>ผู้ขนส่ง</h3><p>ประกาศความจุที่เหลือในเที่ยวกลับและพิจารณางานที่เหมาะกับเที่ยวของคุณ</p><Link className="primary" to="/register?role=carrier">สมัครเป็นผู้ขนส่ง</Link></article>
        </div>
      </section>
      <footer className="container workflow"><small>Backhaul Connect · โครงการวิชา Object-Oriented Programming</small></footer>
    </main>
  );
}
