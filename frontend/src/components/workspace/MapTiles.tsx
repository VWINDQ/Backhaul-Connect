import { useState } from 'react';
import { TileLayer } from 'react-leaflet';

export function MapTiles({ onUnavailable }: { onUnavailable: (unavailable: boolean) => void }) {
  const [events] = useState(() => ({
    loading: () => onUnavailable(false),
    tileerror: () => onUnavailable(true),
  }));
  return <TileLayer url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors · <a href="https://www.openstreetmap.org/fixthemap">แก้ไขแผนที่</a>'
    eventHandlers={events} />;
}
