import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { session } from '../auth/Account';
import { PageTitle, Pagination, QueryState, read, timeLabel } from './shared';

export function Incoming() {
  const [page, change] = useState(0);
  const list = useQuery({
    queryKey: ['carrier', 'incoming', page],
    queryFn: async ({ signal }) => read(await session.api.GET('/api/v1/bookings', {
      params: { query: { page, status: 'PENDING' } }, signal,
    })),
  });
  return <>
    <PageTitle title="คำขอจองเข้า" />
    <QueryState pending={list.isPending} error={list.error} retry={() => void list.refetch()} />
    {list.data && <>
      <div className="carrier-items">
        {!list.data.items.length && <p>ยังไม่มีคำขอที่รอการตอบกลับ</p>}
        {list.data.items.map((item) => <Link className="carrier-row" key={item.id} to={item.id}>
          <strong>คำขอ #{item.id} · {item.cargo.name}</strong>
          <span>{item.cargoCapacity.weightKg} kg · {item.cargoCapacity.volumeM3} m³</span>
          <span>{timeLabel(item.shipment.earliestPickupAt)}</span>
          <span className="carrier-badge">{item.quotedAmountThb} บาท</span>
        </Link>)}
      </div>
      <Pagination {...list.data} change={change} />
    </>}
  </>;
}
