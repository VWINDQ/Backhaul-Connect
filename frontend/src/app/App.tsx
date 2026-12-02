import { useEffect, useRef } from 'react';
import { Route, Routes, Link, useLocation, useNavigationType } from 'react-router';
import { MapPin, Truck } from 'lucide-react';
import { AccountArea, Authentication } from '../features/auth/Account';

import { CarrierLayout } from '../features/carrier/CarrierLayout';
import { Dashboard } from '../features/carrier/Dashboard';
import { Incoming } from '../features/carrier/Incoming';
import { TripPage, Trips } from '../features/carrier/Trips';
import { VehiclePage, Vehicles } from '../features/carrier/Vehicles';

import { ShipperLayout } from '../features/shipper/ShipperLayout';
import { ShipperDashboard } from '../features/shipper/Dashboard';
import { Requests, RequestPage } from '../features/shipper/Requests';
import { Matching } from '../features/shipper/Matching';

import { BookingDetails, BookingList } from '../features/bookings/Bookings';
import { RouteComparison } from '../features/bookings/RouteComparison';
import '../features/bookings/bookings.css';
import { Impact } from '../features/impact/Impact';
import { AdminLayout, Operations, Users } from '../features/admin/Admin';

export function App() {
  const { pathname } = useLocation();
  const navigation = useNavigationType();
  const previousPath = useRef(pathname);
  useEffect(() => {
    if (previousPath.current === pathname) return;
    previousPath.current = pathname;
    document.getElementById('main')?.focus({ preventScroll: true });
    if (navigation !== 'POP') window.scrollTo(0, 0);
  }, [pathname, navigation]);

  const workspace = /^\/(carrier|shipper|admin|profile)(?:\/|$)/.test(pathname);
  return (
    <>
      <a className="skip" href="#main" onClick={(event) => {
        const main = document.getElementById('main');
        if (!main) return;
        event.preventDefault();
        main.focus();
        main.scrollIntoView({ block: 'start' });
      }}>ข้ามไปยังเนื้อหา</a>
      <header className="masthead">
        <Link to="/" className="brand"><Truck size={22} aria-hidden="true" /> Backhaul Connect</Link>
        {!workspace && <nav aria-label="หลัก"><Link to="/login">เข้าสู่ระบบ</Link><Link to="/register">สมัครสมาชิก</Link></nav>}
      </header>
      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/login" element={<Authentication key="login" flow="login" />} />
        <Route path="/register" element={<Authentication key="register" flow="register" />} />
        <Route path="/profile" element={<AccountArea />} />
        <Route path="/carrier" element={<CarrierLayout />}>
          <Route index element={<Dashboard />} />
          <Route path="impact" element={<Impact scope="carrier" />} />
          <Route path="vehicles" element={<Vehicles />} />
          <Route path="vehicles/new" element={<VehiclePage mode="new" />} />
          <Route path="vehicles/:id" element={<VehiclePage mode="detail" />} />
          <Route path="vehicles/:id/edit" element={<VehiclePage mode="edit" />} />
          <Route path="trips" element={<Trips />} />
          <Route path="trips/new" element={<TripPage mode="new" />} />
          <Route path="trips/:id" element={<TripPage mode="detail" />} />
          <Route path="trips/:id/edit" element={<TripPage mode="edit" />} />
          <Route path="incoming" element={<Incoming />} />
          <Route path="incoming/:id" element={<BookingDetails role="carrier" incoming />} />
          <Route path="bookings" element={<BookingList role="carrier" />} />
          <Route path="bookings/:id" element={<BookingDetails role="carrier" />} />
          <Route path="bookings/:id/tracking" element={<BookingDetails role="carrier" tracking />} />
        </Route>
        <Route path="/shipper" element={<ShipperLayout />}>
          <Route index element={<ShipperDashboard />} />
          <Route path="impact" element={<Impact scope="shipper" />} />
          <Route path="requests" element={<Requests />} />
          <Route path="requests/new" element={<RequestPage mode="new" />} />
          <Route path="requests/:id" element={<RequestPage mode="detail" />} />
          <Route path="requests/:id/edit" element={<RequestPage mode="edit" />} />
          <Route path="requests/:id/matches" element={<Matching />} />
          <Route path="requests/:id/matches/:tripId" element={<RouteComparison />} />
          <Route path="bookings" element={<BookingList role="shipper" />} />
          <Route path="bookings/:id" element={<BookingDetails role="shipper" />} />
          <Route path="bookings/:id/tracking" element={<BookingDetails role="shipper" tracking />} />
        </Route>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<Operations />} />
          <Route path="impact" element={<Impact scope="admin" />} />
          <Route path="users" element={<Users />} />
        </Route>
        <Route path="*" element={<main id="main" tabIndex={-1} className="container"><h1>ไม่พบหน้านี้</h1><Link to="/">กลับหน้าแรก</Link></main>} />
      </Routes>
    </>
  );
}

function Landing() {
  return (
    <main id="main" tabIndex={-1}>
      <section className="hero-band">
        <div className="container hero">
        <div>
          <p className="eyebrow">การขนส่งเที่ยวกลับ</p>
          <h1>พื้นที่ว่างบนรถเที่ยวกลับ<br />ไปต่อกับสินค้าของคุณ</h1>
          <p>เชื่อมผู้ส่งสินค้ากับผู้ขนส่งที่มีพื้นที่เหลือในเที่ยวกลับ เปรียบเทียบเวลา ระยะอ้อม และราคาประมาณการก่อนส่งคำขอจอง</p>
          <div className="hero-actions">
            <Link className="primary" to="/login">เข้าสู่ระบบ</Link>
            <Link className="secondary" to="/register">สมัครสมาชิก</Link>
          </div>
        </div>
        <div className="route-card" aria-label="ภาพประกอบลำดับการจับคู่">
          <div><MapPin aria-hidden="true" /> งานขนส่งที่ต้องการรถ</div>
          <div><Truck aria-hidden="true" /> เที่ยวกลับที่มีพื้นที่ว่าง</div>
          <div><MapPin aria-hidden="true" /> จุดหมายของสินค้า</div>
        </div>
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
