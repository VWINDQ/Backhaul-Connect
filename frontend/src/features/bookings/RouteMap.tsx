import { CircleMarker, MapContainer, Polyline, TileLayer, Tooltip } from 'react-leaflet';
import type { LatLngTuple } from 'leaflet';
import 'leaflet/dist/leaflet.css';

type Geometry = { type: 'LineString'; coordinates: number[][] };

export default function RouteMap({ points, original, updated }: {
  points: { label: string; latitude: string; longitude: string }[];
  original?: Geometry | null;
  updated?: Geometry | null;
}) {
  const markers = points.map((point) => ({ ...point, position: [Number(point.latitude), Number(point.longitude)] as LatLngTuple }))
    .filter(({ position: [lat, lon] }) => Number.isFinite(lat) && Number.isFinite(lon) && Math.abs(lat) <= 90 && Math.abs(lon) <= 180);
  const line = (geometry?: Geometry | null): LatLngTuple[] =>
    geometry?.coordinates.filter(([lon, lat]) => Number.isFinite(lat) && Number.isFinite(lon) && Math.abs(lat) <= 90 && Math.abs(lon) <= 180)
      .map(([lon, lat]): LatLngTuple => [lat, lon]) ?? [];
  const before = line(original);
  const after = line(updated);
  const bounds = [...markers.map(({ position }) => position), ...before, ...after];
  if (!bounds.length) return null;
  return <div role="region" aria-label="แผนที่จุดและเส้นทางที่มีสิทธิ์ดู">
    <MapContainer bounds={bounds} boundsOptions={{ padding: [24, 24], maxZoom: 14 }}
      className="carrier-map" scrollWheelZoom={false}>
      <TileLayer url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors' />
      {markers.map(({ label, position }, index) => <CircleMarker key={index} center={position} radius={7}
        pathOptions={{ color: '#171714', fillColor: '#ffcf24', fillOpacity: 1 }}><Tooltip>{label}</Tooltip></CircleMarker>)}
      {before.length >= 2 && <Polyline positions={before} pathOptions={{ color: '#171714', dashArray: '7 6' }} />}
      {after.length >= 2 && <Polyline positions={after} pathOptions={{ color: '#a16d00' }} />}
    </MapContainer>
    {(before.length >= 2 || after.length >= 2) && <p>เส้นประ: เที่ยวเดิม · เส้นทึบ: เที่ยวหลังเพิ่มจุดรับส่ง</p>}
  </div>;
}
