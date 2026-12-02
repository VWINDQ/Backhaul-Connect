import { CircleMarker, MapContainer, TileLayer, useMapEvents } from 'react-leaflet';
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
  return <MapContainer center={point} zoom={showMarker ? 12 : 6} className="carrier-map" scrollWheelZoom={false}>
    <TileLayer url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
      attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors' />
    {showMarker && <CircleMarker center={point} radius={7} pathOptions={{ color: '#171714', fillColor: '#ffcf24', fillOpacity: 1 }} />}
    <ClickPicker onPick={onPick} />
  </MapContainer>;
}
