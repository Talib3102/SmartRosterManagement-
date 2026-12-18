import React, { useMemo, useState } from 'react';
import {
  Building2, Users, Layers, User, LayoutGrid, Search, Edit3, X, AlertCircle, CheckCircle2
} from 'lucide-react';
import {
  DAY_STATUS_META, CALENDAR_LABELS, SHIFT_TYPES, formatShortDay, getDayNum, isSunday
} from '../constants';

const SUB_TABS = [
  { id: 'company', label: 'Company-wide', icon: LayoutGrid },
  { id: 'pod', label: 'Pod-wise', icon: Users },
  { id: 'brand', label: 'Brand-wise', icon: Building2 },
  { id: 'process', label: 'Process-wise', icon: Layers },
  { id: 'employee', label: 'Employee-wise', icon: User },
];

export default function RosterViews({ roster, activeSubTab, setActiveSubTab, onEditEntry, busy }) {
  const [search, setSearch] = useState('');
  const [selectedPodId, setSelectedPodId] = useState('ALL');
  const [selectedEmpId, setSelectedEmpId] = useState(null);
  const [editingCell, setEditingCell] = useState(null);

  const holidayMap = useMemo(() => {
    const m = {};
    (roster?.holidays || []).forEach((h) => { m[h.holidayDate] = h.name; });
    return m;
  }, [roster]);

  const entryMap = useMemo(() => {
    const m = {};
    (roster?.entries || []).forEach((e) => { m[`${e.employeeId}|${e.entryDate}`] = e; });
    return m;
  }, [roster]);

  if (!roster) return null;

  const { dates, pods, employees, brandCoverage, processCoverage } = roster;
  const activeEmpId = selectedEmpId ?? employees[0]?.id;

  const openEditor = (emp, date) => {
    const entry = entryMap[`${emp.id}|${date}`];
    setEditingCell({
      employee: emp,
      date,
      status: entry?.status || 'WORKING',
      shiftType: entry?.shiftType || emp.shiftType,
      overrideNote: entry?.overrideNote || '',
    });
  };

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    if (!editingCell) return;
    await onEditEntry({
      employeeId: editingCell.employee.id,
      entryDate: editingCell.date,
      status: editingCell.status,
      shiftType: editingCell.shiftType,
      overrideNote: editingCell.overrideNote,
    });
    setEditingCell(null);
  };

  return (
    <div className="space-y-4">
      {/* Sub-view Switcher & Filters */}
      <div className="bg-white border border-slate-200 rounded-xl p-3 shadow-sm flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-1">
          {SUB_TABS.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              onClick={() => setActiveSubTab(id)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium inline-flex items-center gap-1.5 transition ${
                activeSubTab === id
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              <Icon className="w-3.5 h-3.5" />
              {label}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {(activeSubTab === 'company' || activeSubTab === 'brand') && (
            <select
              value={selectedPodId}
              onChange={(e) => setSelectedPodId(e.target.value)}
              className="text-xs border border-slate-200 rounded-lg px-2.5 py-1.5 bg-slate-50 text-slate-700"
            >
              <option value="ALL">All Pods</option>
              {pods.map((p) => (
                <option key={p.id} value={String(p.id)}>{p.name}</option>
              ))}
            </select>
          )}
          {activeSubTab !== 'employee' && activeSubTab !== 'process' && (
            <div className="relative">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-2.5 top-1/2 -translate-y-1/2" />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search name, code, brand..."
                className="text-xs pl-8 pr-3 py-1.5 border border-slate-200 rounded-lg bg-slate-50 focus:bg-white focus:outline-none focus:ring-2 focus:ring-indigo-500 w-48"
              />
            </div>
          )}
        </div>
      </div>

      {/* Legend */}
      {(activeSubTab === 'company' || activeSubTab === 'pod' || activeSubTab === 'employee') && (
        <div className="flex flex-wrap items-center gap-2 text-[11px] text-slate-600 px-1">
          {Object.entries(DAY_STATUS_META).map(([k, m]) => (
            <span key={k} className={`inline-flex items-center gap-1 px-2 py-0.5 rounded border ${m.bg}`}>
              <span className="font-bold">{m.code}</span> {m.label}
            </span>
          ))}
          <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded border border-rose-500 bg-rose-50 text-rose-700 font-medium">
            Red ring = Conflict
          </span>
          <span className="text-slate-400 ml-auto">Click any day cell to edit &amp; re-validate</span>
        </div>
      )}

      {/* COMPANY-WIDE VIEW */}
      {activeSubTab === 'company' && (
        <EmployeeGridTable
          title="Company-wide Monthly Roster"
          subtitle="All active employees across pods — click any cell to override status or shift."
          employees={employees.filter((e) => {
            if (selectedPodId !== 'ALL' && String(e.podId) !== selectedPodId) return false;
            const q = search.trim().toLowerCase();
            if (!q) return true;
            return (
              e.fullName.toLowerCase().includes(q) ||
              e.employeeCode.toLowerCase().includes(q) ||
              e.brandCodes.join(',').toLowerCase().includes(q)
            );
          })}
          dates={dates}
          holidayMap={holidayMap}
          entryMap={entryMap}
          onCellClick={openEditor}
        />
      )}

      {/* POD-WISE VIEW */}
      {activeSubTab === 'pod' && (
        <div className="space-y-4">
          {pods.map((pod) => {
            const podEmps = employees.filter((e) => {
              if (e.podId !== pod.id) return false;
              const q = search.trim().toLowerCase();
              if (!q) return true;
              return e.fullName.toLowerCase().includes(q) || e.brandCodes.join(',').toLowerCase().includes(q);
            });
            if (podEmps.length === 0) return null;
            return (
              <EmployeeGridTable
                key={pod.id}
                title={pod.name}
                subtitle={`Pod Lead: ${pod.leadEmployeeName} · ${pod.employeeCount} employees · ${pod.brandCount} brands`}
                accentColor={pod.color}
                employees={podEmps}
                dates={dates}
                holidayMap={holidayMap}
                entryMap={entryMap}
                onCellClick={openEditor}
              />
            );
          })}
        </div>
      )}

      {/* BRAND-WISE VIEW */}
      {activeSubTab === 'brand' && (
        <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-hidden">
          <div className="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold text-slate-900">Brand &amp; Process Daily Coverage Matrix</h3>
              <p className="text-xs text-slate-500">
                Shows available / required staff per brand &amp; process. Red cells flag uncovered or understaffed operating days.
              </p>
            </div>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-xs border-collapse">
              <thead className="bg-slate-50 sticky top-0 z-10">
                <tr>
                  <th className="sticky left-0 z-20 bg-slate-50 text-left px-3 py-2 border-b border-r border-slate-200 min-w-[230px]">
                    Brand · Process · Calendar
                  </th>
                  <th className="text-center px-2 py-2 border-b border-r border-slate-200 min-w-[54px]">Gaps</th>
                  {dates.map((d) => (
                    <th
                      key={d}
                      title={holidayMap[d] || d}
                      className={`px-1 py-1.5 border-b border-r border-slate-100 text-center min-w-[34px] font-medium ${
                        holidayMap[d] ? 'bg-indigo-100 text-indigo-800' : isSunday(d) ? 'bg-slate-100 text-slate-600' : 'text-slate-600'
                      }`}
                    >
                      <div className="text-[10px] opacity-75">{formatShortDay(d)}</div>
                      <div className="font-semibold">{getDayNum(d)}</div>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {brandCoverage
                  .filter((r) => {
                    if (selectedPodId !== 'ALL' && String(r.podId) !== selectedPodId) return false;
                    const q = search.trim().toLowerCase();
                    if (!q) return true;
                    return (
                      r.brandName.toLowerCase().includes(q) ||
                      r.processCode.toLowerCase().includes(q) ||
                      r.assignedEmployees.join(',').toLowerCase().includes(q)
                    );
                  })
                  .map((row) => (
                    <tr key={`${row.brandId}-${row.processTypeId}`} className="hover:bg-slate-50/70">
                      <td className="sticky left-0 z-10 bg-white border-b border-r border-slate-200 px-3 py-2">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="font-semibold text-slate-900">{row.brandName}</span>
                          <span
                            className="text-[10px] font-semibold px-1.5 py-0.5 rounded text-white"
                            style={{ backgroundColor: row.processColor }}
                          >
                            {row.processCode}
                          </span>
                          <span
                            className={`text-[10px] font-medium px-1.5 py-0.5 rounded ${
                              row.singleResourceBrand ? 'bg-amber-50 text-amber-700 border border-amber-200' : 'bg-sky-50 text-sky-700 border border-sky-200'
                            }`}
                          >
                            {row.singleResourceBrand ? 'Solo' : 'Multi'}
                          </span>
                        </div>
                        <div className="text-[10px] text-slate-500 mt-0.5 truncate max-w-[220px]" title={row.assignedEmployees.join(', ')}>
                          {CALENDAR_LABELS[row.operatingCalendar]} · {row.assignedEmployees.length ? row.assignedEmployees.join(', ') : 'Unassigned'}
                        </div>
                      </td>
                      <td className="border-b border-r border-slate-200 text-center px-2">
                        {row.gapDays === 0 ? (
                          <span className="inline-flex items-center justify-center w-6 h-6 rounded-full bg-emerald-50 text-emerald-700 font-bold text-[11px]">0</span>
                        ) : (
                          <span className="inline-flex items-center justify-center px-1.5 h-6 rounded-full bg-rose-600 text-white font-bold text-[11px]">{row.gapDays}</span>
                        )}
                      </td>
                      {row.days.map((cell) => {
                        if (!cell.operatingDay || cell.requiredCount === 0) {
                          return (
                            <td
                              key={cell.date}
                              title={`${cell.date}: Not operating${cell.holiday ? ' (Holiday)' : ''}`}
                              className="border-b border-r border-slate-100 text-center text-slate-300 bg-slate-50/70"
                            >
                              —
                            </td>
                          );
                        }
                        return (
                          <td
                            key={cell.date}
                            title={`${cell.date}\nWorking: ${cell.workingEmployeeNames.join(', ') || 'NONE'}\nOff/Unavail: ${cell.unavailableEmployeeNames.join(', ') || 'None'}`}
                            className={`border-b border-r border-slate-100 text-center font-semibold text-[10px] ${
                              cell.met ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-600 text-white'
                            }`}
                          >
                            {cell.availableCount}/{cell.requiredCount}
                          </td>
                        );
                      })}
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* PROCESS-WISE VIEW */}
      {activeSubTab === 'process' && (
        <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-hidden">
          <div className="px-5 py-3.5 border-b border-slate-200">
            <h3 className="text-sm font-semibold text-slate-900">Process-wise Daily Staffing Overview</h3>
            <p className="text-xs text-slate-500">Total active staff vs required slots across all brands running each process.</p>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-xs border-collapse">
              <thead className="bg-slate-50">
                <tr>
                  <th className="sticky left-0 z-20 bg-slate-50 text-left px-3 py-2 border-b border-r border-slate-200 min-w-[200px]">
                    Process Type
                  </th>
                  {dates.map((d) => (
                    <th
                      key={d}
                      className={`px-1 py-1.5 border-b border-r border-slate-100 text-center min-w-[36px] ${
                        holidayMap[d] ? 'bg-indigo-100 text-indigo-800' : isSunday(d) ? 'bg-slate-100 text-slate-600' : 'text-slate-600'
                      }`}
                    >
                      <div className="text-[10px]">{formatShortDay(d)}</div>
                      <div className="font-semibold">{getDayNum(d)}</div>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {processCoverage.map((proc) => (
                  <tr key={proc.processTypeId} className="hover:bg-slate-50/60">
                    <td className="sticky left-0 z-10 bg-white border-b border-r border-slate-200 px-3 py-2.5">
                      <div className="flex items-center gap-2">
                        <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: proc.processColor }} />
                        <span className="font-semibold text-slate-900">{proc.processName}</span>
                      </div>
                      <div className="text-[10px] text-slate-500 mt-0.5">
                        {proc.processCode} · {proc.brandCount} brands · {proc.employeeCount} assigned staff
                      </div>
                    </td>
                    {proc.days.map((ds) => (
                      <td
                        key={ds.date}
                        title={`${proc.processCode} on ${ds.date}\nCovered: ${ds.brandsCovered}/${ds.brandsOperating} brands\nStaff: ${ds.availableTotal}/${ds.requiredTotal}\nGaps: ${ds.gapCount}`}
                        className={`border-b border-r border-slate-100 text-center py-2 text-[10px] font-semibold ${
                          ds.brandsOperating === 0
                            ? 'bg-slate-50 text-slate-300'
                            : ds.gapCount > 0
                            ? 'bg-rose-100 text-rose-800'
                            : 'bg-emerald-50 text-emerald-700'
                        }`}
                      >
                        {ds.brandsOperating === 0 ? '—' : `${ds.availableTotal}/${ds.requiredTotal}`}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* EMPLOYEE-WISE VIEW */}
      {activeSubTab === 'employee' && (
        <EmployeePersonalView
          employees={employees}
          activeEmpId={activeEmpId}
          setSelectedEmpId={setSelectedEmpId}
          dates={dates}
          holidayMap={holidayMap}
          entryMap={entryMap}
          conflicts={roster.conflicts}
          onEditCell={openEditor}
        />
      )}

      {/* Manual Edit Modal */}
      {editingCell && (
        <div className="fixed inset-0 z-50 bg-slate-900/50 flex items-center justify-center p-4">
          <form
            onSubmit={handleSaveEdit}
            className="bg-white rounded-xl shadow-xl border border-slate-200 w-full max-w-md overflow-hidden"
          >
            <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
              <div>
                <h3 className="text-sm font-semibold text-slate-900 inline-flex items-center gap-1.5">
                  <Edit3 className="w-4 h-4 text-indigo-600" /> Edit Roster Entry
                </h3>
                <p className="text-xs text-slate-500 mt-0.5">
                  {editingCell.employee.fullName} ({editingCell.employee.employeeCode}) · {editingCell.date}
                </p>
              </div>
              <button type="button" onClick={() => setEditingCell(null)} className="text-slate-400 hover:text-slate-600">
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="p-5 space-y-4">
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Day Status</label>
                <select
                  value={editingCell.status}
                  onChange={(e) => setEditingCell({ ...editingCell, status: e.target.value })}
                  className="w-full text-sm border border-slate-300 rounded-lg px-3 py-2"
                >
                  {Object.entries(DAY_STATUS_META).map(([k, m]) => (
                    <option key={k} value={k}>{m.label} ({m.code})</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Shift Type</label>
                <select
                  value={editingCell.shiftType}
                  onChange={(e) => setEditingCell({ ...editingCell, shiftType: e.target.value })}
                  className="w-full text-sm border border-slate-300 rounded-lg px-3 py-2"
                >
                  {SHIFT_TYPES.map((s) => (
                    <option key={s} value={s}>{s}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700 mb-1">Override Note</label>
                <input
                  value={editingCell.overrideNote}
                  onChange={(e) => setEditingCell({ ...editingCell, overrideNote: e.target.value })}
                  placeholder="Reason for manual change..."
                  className="w-full text-sm border border-slate-300 rounded-lg px-3 py-2"
                />
              </div>
              <div className="p-3 rounded-lg bg-indigo-50 text-xs text-indigo-800 border border-indigo-100">
                Saving will immediately re-validate all brands, processes, and shift rules for this month.
              </div>
            </div>
            <div className="px-5 py-3 bg-slate-50 border-t border-slate-200 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditingCell(null)}
                className="px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-200 rounded-lg"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={busy}
                className="px-4 py-1.5 text-xs font-semibold text-white bg-indigo-600 hover:bg-indigo-700 rounded-lg disabled:opacity-50"
              >
                {busy ? 'Validating...' : 'Save & Re-validate'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}

function EmployeeGridTable({ title, subtitle, accentColor, employees, dates, holidayMap, entryMap, onCellClick }) {
  return (
    <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-hidden">
      <div className="px-5 py-3 border-b border-slate-200 flex items-center gap-2.5">
        {accentColor && <span className="w-3 h-3 rounded-full" style={{ backgroundColor: accentColor }} />}
        <div>
          <h3 className="text-sm font-semibold text-slate-900">{title}</h3>
          <p className="text-xs text-slate-500">{subtitle}</p>
        </div>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-xs border-collapse">
          <thead className="bg-slate-50 sticky top-0 z-10">
            <tr>
              <th className="sticky left-0 z-20 bg-slate-50 text-left px-3 py-2 border-b border-r border-slate-200 min-w-[215px]">
                Employee · Brands · Pref Off
              </th>
              {dates.map((d) => (
                <th
                  key={d}
                  title={holidayMap[d] ? `Holiday: ${holidayMap[d]}` : d}
                  className={`px-0.5 py-1.5 border-b border-r border-slate-100 text-center min-w-[30px] font-medium ${
                    holidayMap[d] ? 'bg-indigo-100 text-indigo-800' : isSunday(d) ? 'bg-slate-100 text-slate-600' : 'text-slate-600'
                  }`}
                >
                  <div className="text-[9px] uppercase opacity-75">{formatShortDay(d)}</div>
                  <div className="font-semibold text-[11px]">{getDayNum(d)}</div>
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {employees.map((emp) => (
              <tr key={emp.id} className="hover:bg-slate-50/70">
                <td className="sticky left-0 z-10 bg-white border-b border-r border-slate-200 px-3 py-2">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold text-slate-900 truncate">{emp.fullName}</span>
                    <span className="text-[10px] text-slate-400 shrink-0">{emp.employeeCode}</span>
                  </div>
                  <div className="text-[10px] text-slate-500 mt-0.5 flex items-center gap-1 flex-wrap">
                    <span className="font-medium text-indigo-600">
                      {emp.brandCodes.length ? emp.brandCodes.join(', ') : 'Backup Floater'}
                    </span>
                    <span>·</span>
                    <span>{emp.preferredWeeklyOff ? emp.preferredWeeklyOff.slice(0, 3) : '—'} off</span>
                  </div>
                </td>
                {dates.map((d) => {
                  const entry = entryMap[`${emp.id}|${d}`];
                  const status = entry?.status || 'WORKING';
                  const meta = DAY_STATUS_META[status] || DAY_STATUS_META.WORKING;
                  const conflictRing = entry?.hasConflict ? 'ring-2 ring-inset ring-rose-500' : '';
                  const overrideDot = entry?.manualOverride ? 'underline decoration-2 decoration-indigo-600' : '';
                  return (
                    <td
                      key={d}
                      onClick={() => onCellClick(emp, d)}
                      title={`${emp.fullName} on ${d}: ${meta.label}${entry?.overrideNote ? `\nNote: ${entry.overrideNote}` : ''}${entry?.hasConflict ? '\n⚠ Mandatory conflict on this day' : ''}`}
                      className={`border-b border-r border-slate-100 text-center cursor-pointer hover:brightness-95 transition p-0.5 ${meta.bg} ${conflictRing}`}
                    >
                      <span className={`text-[10px] font-bold ${overrideDot}`}>{meta.code}</span>
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function EmployeePersonalView({ employees, activeEmpId, setSelectedEmpId, dates, holidayMap, entryMap, conflicts, onEditCell }) {
  const emp = employees.find((e) => e.id === activeEmpId) || employees[0];
  if (!emp) return null;

  const counts = { WORKING: 0, WEEKLY_OFF: 0, PUBLIC_HOLIDAY: 0, LEAVE: 0 };
  dates.forEach((d) => {
    const s = entryMap[`${emp.id}|${d}`]?.status || 'WORKING';
    if (s === 'WORKING') counts.WORKING++;
    else if (s === 'WEEKLY_OFF') counts.WEEKLY_OFF++;
    else if (s === 'PUBLIC_HOLIDAY') counts.PUBLIC_HOLIDAY++;
    else counts.LEAVE++;
  });

  const empConflicts = conflicts.filter((c) => c.employeeId === emp.id);
  const firstDow = (new Date(dates[0] + 'T00:00:00').getDay() + 6) % 7; // Mon=0

  return (
    <div className="grid grid-cols-1 lg:grid-cols-4 gap-5">
      {/* Selector Sidebar */}
      <div className="bg-white border border-slate-200 rounded-xl p-3 shadow-sm max-h-[600px] overflow-y-auto space-y-1">
        <div className="px-2 py-1 text-xs font-semibold text-slate-500 uppercase tracking-wide">Select Employee</div>
        {employees.map((e) => (
          <button
            key={e.id}
            onClick={() => setSelectedEmpId(e.id)}
            className={`w-full text-left px-3 py-2 rounded-lg text-xs transition ${
              e.id === emp.id ? 'bg-indigo-50 text-indigo-800 border border-indigo-200' : 'hover:bg-slate-50 text-slate-700'
            }`}
          >
            <div className="font-semibold">{e.fullName}</div>
            <div className="text-[10px] text-slate-500">{e.podName} · {e.brandCodes.join(', ') || 'Floater'}</div>
          </button>
        ))}
      </div>

      {/* Calendar Card */}
      <div className="lg:col-span-3 space-y-4">
        <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <div className="flex flex-wrap items-start justify-between gap-4 pb-4 border-b border-slate-100">
            <div>
              <h3 className="text-lg font-bold text-slate-900">{emp.fullName}</h3>
              <p className="text-xs text-slate-500 mt-0.5">
                {emp.employeeCode} · {emp.podName} · {emp.role.replace('_', ' ')} · {emp.shiftType} shift
              </p>
              <div className="flex flex-wrap gap-1.5 mt-2">
                {emp.brandCodes.length ? emp.brandCodes.map((b) => (
                  <span key={b} className="text-[11px] font-semibold px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 border border-indigo-200">{b}</span>
                )) : <span className="text-xs text-slate-400">Pod Backup Floater (no primary brand)</span>}
                {emp.processCodes.map((p) => (
                  <span key={p} className="text-[11px] font-medium px-2 py-0.5 rounded bg-slate-100 text-slate-700">{p}</span>
                ))}
              </div>
            </div>
            <div className="flex gap-2 text-center">
              <StatPill label="Working" value={counts.WORKING} cls="bg-emerald-50 text-emerald-700" />
              <StatPill label="Weekly Off" value={counts.WEEKLY_OFF} cls="bg-slate-100 text-slate-700" />
              <StatPill label="Holidays" value={counts.PUBLIC_HOLIDAY} cls="bg-indigo-50 text-indigo-700" />
              <StatPill label="Leaves" value={counts.LEAVE} cls="bg-amber-50 text-amber-800" />
            </div>
          </div>

          <div className="grid grid-cols-7 gap-2 mt-4">
            {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map((d) => (
              <div key={d} className="text-center text-[11px] font-semibold text-slate-500 py-1">{d}</div>
            ))}
            {Array.from({ length: firstDow }).map((_, i) => <div key={`blank-${i}`} />)}
            {dates.map((d) => {
              const entry = entryMap[`${emp.id}|${d}`];
              const status = entry?.status || 'WORKING';
              const meta = DAY_STATUS_META[status] || DAY_STATUS_META.WORKING;
              return (
                <button
                  key={d}
                  onClick={() => onEditCell(emp, d)}
                  className={`text-left p-2 rounded-lg border transition hover:ring-2 hover:ring-indigo-400 min-h-[68px] flex flex-col justify-between ${meta.bg} ${
                    entry?.hasConflict ? 'ring-2 ring-rose-500' : ''
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold">{getDayNum(d)}</span>
                    <span className="text-[10px] font-bold px-1 rounded bg-white/70">{meta.code}</span>
                  </div>
                  <div className="text-[10px] truncate opacity-90">
                    {holidayMap[d] ? holidayMap[d] : meta.label}
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Employee Conflicts / Notices */}
        <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
          <h4 className="text-sm font-semibold text-slate-900 mb-2">Alerts &amp; Preference Notices</h4>
          {empConflicts.length === 0 ? (
            <p className="text-xs text-emerald-700 inline-flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4" /> No conflicts or preference violations for {emp.fullName}.
            </p>
          ) : (
            <div className="space-y-2">
              {empConflicts.map((c) => (
                <div
                  key={c.id}
                  className={`text-xs p-2.5 rounded-lg border flex items-start gap-2 ${
                    c.severity === 'MANDATORY' ? 'bg-rose-50 border-rose-200 text-rose-800' : 'bg-amber-50 border-amber-200 text-amber-800'
                  }`}
                >
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <div>
                    <div className="font-semibold">{c.conflictDate} · {c.conflictType.replace(/_/g, ' ')}</div>
                    <div>{c.message}</div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

function StatPill({ label, value, cls }) {
  return (
    <div className={`px-3 py-1.5 rounded-lg ${cls}`}>
      <div className="text-lg font-bold leading-none">{value}</div>
      <div className="text-[10px] mt-1 font-medium">{label}</div>
    </div>
  );
}
