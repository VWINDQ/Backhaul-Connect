import { useState } from 'react';
import { MapTiles } from '../../components/workspace/MapTiles';
import { CircleMarker, MapContainer, useMapEvents } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';

function ClickPicker({ onPick }: { onPick: (lat: number, lon: number) => void }) {
  useMapEvents({ click: ({ latlng }) => {
    const point = latlng.wrap();
    onPick(point.lat, point.lng);
  } });
  return null;
}

export default function PointMap({ point, showMarker, onPick }: {
  point: [number, number]; showMarker: boolean; onPick: (latitude: number, longitude: number) => void;
}) {
  const [unavailable, setUnavailable] = useState(false);
  return <div role="region" aria-label="แผนที่สำหรับเลือกพิกัด">
    <MapContainer center={point} zoom={showMarker ? 12 : 6} className="carrier-map" scrollWheelZoom={false}>
      <MapTiles onUnavailable={setUnavailable} />
      {showMarker && <CircleMarker center={point} radius={7} pathOptions={{ color: '#171714', fillColor: '#ffcf24', fillOpacity: 1 }} />}
      <ClickPicker onPick={onPick} />
    </MapContainer>
    {unavailable && <p role="status">พื้นแผนที่โหลดไม่ได้ในขณะนี้ กรอกละติจูดและลองจิจูดในช่องด้านบนได้</p>}
  </div>;
}
