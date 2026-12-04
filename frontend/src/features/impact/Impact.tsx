import { useState, type FormEvent } from 'react';
import { useQuery } from '@tanstack/react-query';
import { bangkokReportInput, reportUtc } from './reportTime';
import { session } from '../auth/Account';
import { PageTitle, QueryState, read, timeLabel, type Schema } from '../carrier/shared';
import './impact.css';

const metrics = [
  ['weightUtilization', 'การใช้ความจุตามน้ำหนัก', '%'],
  ['volumeUtilization', 'การใช้ความจุตามปริมาตร', '%'],
  ['reservedWeightShare', 'สัดส่วนน้ำหนักที่จอง', '%'],
  ['reservedVolumeShare', 'สัดส่วนปริมาตรที่จอง', '%'],
  ['estimatedCostSavingsThb', 'ต้นทุนที่ประหยัดโดยประมาณ', 'บาท'],
  ['estimatedCo2AvoidedKg', 'CO₂ ที่ลดได้โดยประมาณ', 'กก. CO₂'],
] as const;

const sources = { LIVE: 'LIVE · ข้อมูลเส้นทางจริง', FIXTURE: 'FIXTURE · ข้อมูลเส้นทางตัวอย่าง' };
const reasons: Record<string, string> = {
  MIXED_ROUTE_SOURCES_USE_SEPARATE_GROUPS: 'ดูผลจาก LIVE และ FIXTURE แยกกันในแต่ละกลุ่ม',
  CARRIER_HAS_NO_REQUEST_COHORT: 'อัตราการจับคู่ใช้กลุ่มคำร้องของผู้ส่งสินค้า',
  EMPTY_MATCHING_COHORT: 'ไม่มีคำร้องในกลุ่มที่ใช้คำนวณอัตราการจับคู่',
  ORIGINAL_LOAD_UNKNOWN_FOR_SOME_COMPLETED_TRIPS: 'บางเที่ยวมีข้อมูลน้ำหนักหรือปริมาตรเดิมไม่ครบ',
  BASELINE_OR_FACTORS_MISSING_FOR_SOME_COMPLETED_TRIPS: 'บางงานขาดข้อมูลอ้างอิงหรือปัจจัยคำนวณค่าประมาณ',
};

function Metric({ label, value, unit, coverage }: {
  label: string; value: string | number | null; unit?: string; coverage?: string;
}) {
  return <div className="impact-metric">
    <dt>{label}</dt><dd>{value === null ? 'N/A' : <>{value}{unit && <small> {unit}</small>}</>}</dd>
    {coverage && <dd className="impact-coverage">{coverage}</dd>}
  </div>;
}

function MetricGrid({ values, covered, missing }: {
  values: Schema['ImpactMetrics']; covered: Schema['MetricCounts']; missing: Schema['MetricCounts'];
}) {
  return <dl className="impact-grid">{metrics.map(([key, label, unit]) => <Metric key={key} label={label}
    value={values[key]} unit={unit} coverage={`มีข้อมูล ${covered[key]} · ขาดข้อมูล ${missing[key]}`} />)}</dl>;
}

function ImpactReport({ data }: { data: Schema['ImpactView'] }) {
  const coverage = data.metricCoverage;
  return <>
    <section className="carrier-card carrier-flow">
      <h2>ผลการขนส่งและการจับคู่</h2>
      <p>{timeLabel(data.from)} ถึงก่อน {timeLabel(data.to)} · ข้อมูล ณ {timeLabel(data.asOf)} (เวลาไทย)</p>
      {data.completedShipments === 0 && <p>ไม่มีงานส่งสำเร็จในช่วงเวลาที่เลือก</p>}
      <dl className="impact-grid">
        <Metric label="งานส่งสำเร็จ" value={data.completedShipments} />
        <Metric label="ผู้ส่งสินค้าที่ได้รับประโยชน์" value={data.benefitedShippers} />
        <Metric label="จับคู่สำเร็จ" value={data.successfulMatches} />
        <Metric label="คำร้องในกลุ่มที่ประเมิน" value={data.matchingCohortSize} />
        <Metric label="อัตราการจับคู่สำเร็จ" value={data.matchingSuccessRate} unit="%" />
      </dl>
      {data.sourceKinds.length > 0 && <p>แหล่งเส้นทาง {data.sourceKinds.map((source) => sources[source]).join(' / ')}</p>}
      {Object.entries(coverage.cohortSuccessesBySource).map(([source, count]) =>
        <p key={source}>จับคู่สำเร็จจาก {source} {count} รายการ</p>)}
    </section>
    {data.sourceKinds.length < 2 && coverage.bySource.length === 0 && <section className="carrier-card carrier-flow">
      <h2>ความจุ ต้นทุน และการปล่อย CO₂</h2>
      <MetricGrid values={data} covered={coverage.covered} missing={coverage.missing} />
    </section>}
    {coverage.bySource.map((group) => <section className="carrier-card carrier-flow" key={group.sourceKind}>
      <h2>{sources[group.sourceKind]}</h2>
      <p>{group.completedShipments} งานส่งสำเร็จ · ผู้ส่งสินค้าที่ได้รับประโยชน์ {group.benefitedShippers} ราย</p>
      <MetricGrid values={group.metrics} covered={group.covered} missing={group.missing} />
    </section>)}
    <details className="carrier-card impact-method">
      <summary>วิธีคำนวณ ความครอบคลุม และที่มาของข้อมูล</summary>
      <p>N/A หมายถึงคำนวณค่าไม่ได้หรือใช้ไม่ได้กับขอบเขตนี้ ส่วน 0 คือค่าศูนย์ที่ระบบรายงาน ค่าติดลบแสดงตามที่ระบบคำนวณ</p>
      <p>{coverage.aggregation}</p>
      <ul>{[...coverage.reasons.map((reason) => reasons[reason] ?? reason), ...data.assumptions]
        .map((line) => <li key={line}>{line}</li>)}</ul>
      {coverage.provenance.map((entry, index) => <article key={index}>
        <h3>{entry.sourceKind === 'SYNTHETIC' ? 'ฐานเปรียบเทียบจำลอง (SYNTHETIC)' : 'ฐานเปรียบเทียบอ้างอิง (REFERENCED)'}</h3>
        <p>{entry.assumptions}</p>
        <p>แหล่งต้นทุน {entry.costSource ?? 'N/A'} · แหล่งข้อมูลการปล่อย {entry.emissionSource ?? 'N/A'}</p>
        <p>ต้นทุนอ้างอิง {entry.referenceCostThb ?? 'N/A'} บาท · ระยะทางที่ไม่ต้องวิ่งแยก {entry.avoidedSeparateDistanceKm ?? 'N/A'} กม.</p>
        <p>ปัจจัยการปล่อย (กก. CO₂/กม.) เดิม {entry.originalFactor ?? 'N/A'} · วิ่งแยก {entry.separateFactor ?? 'N/A'} · เมื่อบรรทุก {entry.loadedFactor ?? 'N/A'}</p>
      </article>)}
    </details>
  </>;
}

export function Impact({ scope }: { scope: 'carrier' | 'shipper' | 'admin' }) {
  const [range, setRange] = useState(() => {
    const to = Math.floor(Date.now() / 60_000) * 60_000 - 60_000;
    return { from: new Date(to - 30 * 86_400_000).toISOString(), to: new Date(to).toISOString() };
  });
  const [validation, setValidation] = useState('');
  const query = useQuery({
    queryKey: [scope, 'impact', range],
    queryFn: async ({ signal }) => read(await session.api.GET(
      scope === 'admin' ? '/api/v1/admin/impact' : '/api/v1/impact/me',
      { params: { query: range }, signal },
    )),
  });
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const from = reportUtc(String(fields.get('from')));
    const to = reportUtc(String(fields.get('to')));
    if (from >= to || new Date(to).getTime() > Date.now()) {
      setValidation('เลือกเวลาเริ่มต้นก่อนเวลาสิ้นสุด และเลือกเวลาสิ้นสุดไม่เกินเวลาปัจจุบัน');
      return;
    }
    setValidation('');
    if (from === range.from && to === range.to) void query.refetch();
    else setRange({ from, to });
  }
  return <div className="carrier-flow impact-page">
    <PageTitle title={scope === 'admin' ? 'ผลลัพธ์การขนส่งทั้งระบบ' : 'ผลลัพธ์การขนส่งของฉัน'} />
    <form className="carrier-card carrier-form" onSubmit={submit}>
      <div className="carrier-form-columns">
        <label>ตั้งแต่ (เวลาไทย)<input name="from" type="datetime-local" step="1" required defaultValue={bangkokReportInput(range.from)} /></label>
        <label>ถึงก่อน (เวลาไทย)<input name="to" type="datetime-local" step="1" required defaultValue={bangkokReportInput(range.to)} /></label>
      </div>
      {validation && <p role="alert" className="form-error">{validation}</p>}
      <button className="carrier-action" disabled={query.isFetching}>ดูผลตามช่วงเวลา</button>
    </form>
    <QueryState pending={query.isPending} error={query.error} retry={() => void query.refetch()} />
    {!query.error && query.data && <ImpactReport data={query.data} />}
  </div>;
}
