import { NavLink, Outlet } from 'react-router';
import { ClipboardList, Gauge, Package, Route, Truck, UserRound } from 'lucide-react';
import { RoleGuard } from '../auth/Account';
import './carrier.css';

const navigation = [
  { path: '/carrier', label: 'ภาพรวม', Icon: Gauge },
  { path: '/carrier/vehicles', label: 'ยานพาหนะ', Icon: Truck },
  { path: '/carrier/trips', label: 'เที่ยวรถ', Icon: Route },
  { path: '/carrier/incoming', label: 'คำขอจอง', Icon: ClipboardList },
  { path: '/carrier/bookings', label: 'การจอง', Icon: Package },
  { path: '/profile', label: 'โปรไฟล์', Icon: UserRound },
];

export function CarrierLayout() {
  return <RoleGuard role="CARRIER">
    <div className="carrier-shell">
      <nav className="carrier-nav" aria-label="พื้นที่ผู้ขนส่ง">
        {navigation.map(({ path, label, Icon }) => <NavLink key={path} to={path} end={path === '/carrier'}>
          <Icon size={20} aria-hidden="true" /> <span>{label}</span>
        </NavLink>)}
      </nav>
      <main id="main" tabIndex={-1} className="carrier-main"><Outlet /></main>
    </div>
  </RoleGuard>;
}
