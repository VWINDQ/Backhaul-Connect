export function RoutingAttribution({ live }: { live: boolean }) {
  if (!live) return null;
  return <p>คำนวณเส้นทางโดย <a href="https://project-osrm.org/">OSRM</a> · ข้อมูล <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors (ODbL)</a> · <a href="https://www.openstreetmap.org/fixthemap">แก้ไขแผนที่</a></p>;
}
