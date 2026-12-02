import { ClipboardList, Gauge, Package, UserRound } from 'lucide-react';
import { NavLink, Outlet } from 'react-router';
import { RoleGuard } from '../auth/Account';
import '../carrier/carrier.css';
import './shipper.css';

const navigation = [
  { path: '/shipper', label: 'ภาพรวม', icon: Gauge },
  { path: '/shipper/requests', label: 'คำร้อง', icon: ClipboardList },
  { path: '/shipper/bookings', label: 'การจอง', icon: Package },
  { path: '/profile', label: 'โปรไฟล์', icon: UserRound },
];

export function ShipperLayout() {
  return <RoleGuard role="SHIPPER">
    <div className="carrier-shell">
      <nav className="carrier-nav" aria-label="พื้นที่ผู้ส่งสินค้า">
        {navigation.map(({ path, label, icon: Icon }) => <NavLink key={path} to={path}
          end={path === '/shipper' || path === '/profile'}>
          <Icon size={20} aria-hidden="true" /><span>{label}</span>
        </NavLink>)}
      </nav>
      <main id="main" tabIndex={-1} className="carrier-main"><Outlet /></main>
    </div>
  </RoleGuard>;
}
