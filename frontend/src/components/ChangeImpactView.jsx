import React, { useState } from 'react';
import {
  CalendarClock, AlertTriangle, CheckCircle2, Sparkles, Check, X, Trash2, History, PlayCircle
} from 'lucide-react';
import { api } from '../api';
import { LEAVE_TYPES } from '../constants';

export default function ChangeImpactView({ roster, employees, leaves, onRefreshAll, onAssignBackup, busy }) {
  const defaultDate = roster?.dates?.[16] || roster?.dates?.[0] || '2026-12-17';
  const [empId, setEmpId] = useState(employees?.[0]?.id || '');
  const [startDate, setStartDate] = useState(defaultDate);
  const [endDate, setEndDate] = useState(defaultDate);
  const [leaveType, setLeaveType] = useState('PLANNED_LEAVE');
  const [reason, setReason] = useState('Planned leave / availability change');
  const [simulation, setSimulation] = useState(null);
  const [simLoading, setSimLoading] = useState(false);
  const [error, setError] = useState('');

  const runSimulation = async (targetEmpId = empId, s = startDate, e = endDate) => {
    if (!targetEmpId) return;
    setError('');
    setSimLoading(true);
    try {
      const res = await api.simulateLeave(targetEmpId, s, e, roster?.summary?.id);
      setSimulation(res);
    } catch (err) {
      setError(err.message);
    } finally {
      setSimLoading(false);
    }
  };

  const applyPreset = (type) => {
    // Preset 1: Solo Brand Manager (FitBand Wearable - EMP-015 or first solo employee)
    // Preset 2: 1-of-3 Team Member (PureAura Skincare - EMP-003)
    const target =
      type === 'solo'
        ? employees.find((e) => e.employeeCode === 'EMP-015') || employees.find((e) => e.brandCount === 1)
        : type === 'multiBrand'
        ? employees.find((e) => e.brandCount >= 2)
        : employees.find((e) => e.employeeCode === 'EMP-003') || employees.find((e) => e.brandCount === 1);

    if (!target) return;
    const s = roster?.dates?.[17] || '2026-12-18';
    const e = roster?.dates?.[17] || '2026-12-18';
    setEmpId(target.id);
    setStartDate(s);
    setEndDate(e);
    setReason(
      type === 'solo'
        ? 'Demo: Solo 365-day brand manager emergency leave'
        : type === 'multiBrand'
        ? 'Demo: Multi-brand specialist unavailability check'
        : 'Demo: 1 of 3 PureAura CS team member leave'
    );
    runSimulation(target.id, s, e);
  };

  const submitLeave = async (status) => {
    if (!empId) return;
    setError('');
    try {
      await api.createLeave({
        employeeId: Number(empId),
        startDate,
        endDate,
        leaveType,
        status,
        reason,
        applyToRoster: status === 'APPROVED',
      });
      setSimulation(null);
      await onRefreshAll(`Leave ${status.toLowerCase()} & roster re-validated.`);
    } catch (err) {
      setError(err.message);
    }
  };

  const handleLeaveAction = async (id, status) => {
    await api.updateLeaveStatus(id, status);
    await onRefreshAll(`Leave updated to ${status} & roster re-validated.`);
  };

  const handleDeleteLeave = async (id) => {
    await api.deleteLeave(id);
    await onRefreshAll('Leave removed & roster re-validated.');
  };

  return (
    <div className="space-y-6">
      {/* Interactive Simulator */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-3 mb-4">
          <div>
            <h2 className="text-base font-semibold text-slate-900 inline-flex items-center gap-2">
              <CalendarClock className="w-5 h-5 text-indigo-600" />
              Change Impact Simulator
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Preview the exact brand/process impact before approving a leave or availability change.
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              onClick={() => applyPreset('solo')}
              className="text-xs font-medium px-2.5 py-1.5 rounded-lg bg-rose-50 text-rose-700 border border-rose-200 hover:bg-rose-100"
            >
              Demo: Solo Brand Leave
            </button>
            <button
              onClick={() => applyPreset('team')}
              className="text-xs font-medium px-2.5 py-1.5 rounded-lg bg-emerald-50 text-emerald-700 border border-emerald-200 hover:bg-emerald-100"
            >
              Demo: 1-of-3 Team Leave
            </button>
            <button
              onClick={() => applyPreset('multiBrand')}
              className="text-xs font-medium px-2.5 py-1.5 rounded-lg bg-sky-50 text-sky-700 border border-sky-200 hover:bg-sky-100"
            >
              Demo: Multi-Brand Leave
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-5 gap-3 items-end">
          <div className="md:col-span-2">
            <label className="block text-xs font-medium text-slate-600 mb-1">Employee</label>
            <select
              value={empId}
              onChange={(e) => setEmpId(e.target.value)}
              className="w-full text-xs border border-slate-300 rounded-lg px-2.5 py-2"
            >
              <option value="">Select employee...</option>
              {employees.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.fullName} ({e.employeeCode}) — {e.brandCodes.join(', ') || 'Floater'}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Start Date</label>
            <input
              type="date"
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
              className="w-full text-xs border border-slate-300 rounded-lg px-2.5 py-2"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">End Date</label>
            <input
              type="date"
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
              className="w-full text-xs border border-slate-300 rounded-lg px-2.5 py-2"
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Leave Type</label>
            <select
              value={leaveType}
              onChange={(e) => setLeaveType(e.target.value)}
              className="w-full text-xs border border-slate-300 rounded-lg px-2.5 py-2"
            >
              {LEAVE_TYPES.map((t) => (
                <option key={t} value={t}>{t.replace(/_/g, ' ')}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-5 gap-3 items-center mt-3">
          <input
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Reason / note..."
            className="md:col-span-3 text-xs border border-slate-300 rounded-lg px-3 py-2"
          />
          <button
            onClick={() => runSimulation()}
            disabled={!empId || simLoading}
            className="text-xs font-semibold px-4 py-2 rounded-lg bg-slate-900 hover:bg-slate-800 text-white inline-flex items-center justify-center gap-1.5 disabled:opacity-50"
          >
            <PlayCircle className="w-3.5 h-3.5" />
            {simLoading ? 'Simulating...' : 'Simulate Impact'}
          </button>
          <button
            onClick={() => submitLeave('APPROVED')}
            disabled={!empId || busy}
            className="text-xs font-semibold px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
          >
            Approve &amp; Update Roster
          </button>
        </div>

        {error && (
          <div className="mt-3 p-2.5 rounded-lg bg-rose-50 border border-rose-200 text-xs text-rose-700">{error}</div>
        )}

        {/* Simulation Result */}
        {simulation && (
          <div
            className={`mt-5 rounded-xl border p-4 ${
              simulation.safeToApprove ? 'bg-emerald-50/60 border-emerald-200' : 'bg-rose-50/60 border-rose-200'
            }`}
          >
            <div className="flex flex-wrap items-start justify-between gap-2 mb-3">
              <div className="flex items-start gap-2.5">
                {simulation.safeToApprove ? (
                  <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
                ) : (
                  <AlertTriangle className="w-5 h-5 text-rose-600 shrink-0 mt-0.5" />
                )}
                <div>
                  <h3 className="text-sm font-bold text-slate-900">
                    Impact Preview for {simulation.employeeName} ({simulation.startDate} to {simulation.endDate})
                  </h3>
                  <p className="text-xs text-slate-700 mt-0.5">{simulation.summary}</p>
                </div>
              </div>
              <div className="flex gap-2 text-[11px] font-semibold">
                <span className="px-2 py-1 rounded bg-white border border-slate-200">
                  {simulation.totalImpactedBrands} brand(s)
                </span>
                <span className="px-2 py-1 rounded bg-emerald-100 text-emerald-800">
                  {simulation.coveredByTeamSlots} covered
                </span>
                <span className="px-2 py-1 rounded bg-rose-100 text-rose-800">
                  {simulation.totalGapSlots} gap(s)
                </span>
              </div>
            </div>

            {simulation.items.length > 0 && (
              <div className="space-y-2">
                {simulation.items.map((item, idx) => (
                  <div
                    key={`${item.date}-${item.brandId}-${item.processTypeId}-${idx}`}
                    className={`bg-white border rounded-lg p-3 text-xs ${
                      item.createsGap ? 'border-rose-300' : 'border-emerald-200'
                    }`}
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-slate-900">{item.date}</span>
                        <span className="font-semibold text-indigo-700">{item.brandName} · {item.processCode}</span>
                        <span
                          className={`text-[10px] px-1.5 py-0.5 rounded font-semibold ${
                            item.singleResourceBrand ? 'bg-amber-100 text-amber-800' : 'bg-sky-100 text-sky-800'
                          }`}
                        >
                          {item.singleResourceBrand ? 'Solo Brand' : 'Multi-Employee Team'}
                        </span>
                      </div>
                      <span
                        className={`font-semibold px-2 py-0.5 rounded-full ${
                          item.createsGap ? 'bg-rose-600 text-white' : 'bg-emerald-100 text-emerald-800'
                        }`}
                      >
                        {item.availableBefore} → {item.availableAfter} / {item.requiredCount} required
                      </span>
                    </div>
                    {!item.createsGap && item.remainingEmployees.length > 0 && (
                      <p className="text-[11px] text-emerald-700 mt-1">
                        Maintained by remaining teammate(s): {item.remainingEmployees.join(', ')}
                      </p>
                    )}
                    {item.createsGap && item.backupCandidates?.length > 0 && (
                      <div className="mt-2 flex flex-wrap items-center gap-1.5">
                        <span className="text-[10px] font-semibold text-slate-500 inline-flex items-center gap-1">
                          <Sparkles className="w-3 h-3 text-indigo-500" /> Suggested backups:
                        </span>
                        {item.backupCandidates.slice(0, 3).map((b) => (
                          <button
                            key={b.employeeId}
                            disabled={busy}
                            onClick={() =>
                              onAssignBackup({
                                backupEmployeeId: b.employeeId,
                                date: item.date,
                                brandId: item.brandId,
                                processTypeId: item.processTypeId,
                                note: `Pre-assigned backup for ${simulation.employeeName}'s leave`,
                              })
                            }
                            className="text-[10px] font-medium px-2 py-1 rounded bg-indigo-50 hover:bg-indigo-100 text-indigo-700 border border-indigo-200"
                            title={b.reason}
                          >
                            + {b.fullName} ({b.score}%)
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      {/* Leaves List + Change Audit Log */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl shadow-sm overflow-hidden">
          <div className="px-5 py-3.5 border-b border-slate-200">
            <h3 className="text-sm font-semibold text-slate-900">Planned Leaves &amp; Approved Comp-Offs</h3>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead className="bg-slate-50 border-b border-slate-200 text-slate-600">
                <tr>
                  <th className="text-left px-4 py-2.5">Employee</th>
                  <th className="text-left px-3 py-2.5">Dates</th>
                  <th className="text-left px-3 py-2.5">Type</th>
                  <th className="text-left px-3 py-2.5">Status</th>
                  <th className="text-right px-4 py-2.5">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {leaves.map((l) => (
                  <tr key={l.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-2.5">
                      <div className="font-semibold text-slate-900">{l.employeeName}</div>
                      <div className="text-[10px] text-slate-500">
                        {l.podName} · {l.impactedBrands.length ? l.impactedBrands.join(', ') : 'Floater'}
                      </div>
                    </td>
                    <td className="px-3 py-2.5 text-slate-700 whitespace-nowrap">
                      {l.startDate === l.endDate ? l.startDate : `${l.startDate} → ${l.endDate}`}
                    </td>
                    <td className="px-3 py-2.5 text-slate-600">{l.leaveType.replace(/_/g, ' ')}</td>
                    <td className="px-3 py-2.5">
                      <span
                        className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                          l.status === 'APPROVED'
                            ? 'bg-emerald-50 text-emerald-700'
                            : l.status === 'PENDING'
                            ? 'bg-amber-50 text-amber-800'
                            : 'bg-slate-100 text-slate-500'
                        }`}
                      >
                        {l.status}
                      </span>
                    </td>
                    <td className="px-4 py-2.5 text-right whitespace-nowrap space-x-1">
                      {l.status === 'PENDING' && (
                        <>
                          <button
                            onClick={() => handleLeaveAction(l.id, 'APPROVED')}
                            title="Approve & Apply"
                            className="p-1 rounded bg-emerald-50 text-emerald-700 hover:bg-emerald-100"
                          >
                            <Check className="w-3.5 h-3.5" />
                          </button>
                          <button
                            onClick={() => handleLeaveAction(l.id, 'REJECTED')}
                            title="Reject"
                            className="p-1 rounded bg-rose-50 text-rose-700 hover:bg-rose-100"
                          >
                            <X className="w-3.5 h-3.5" />
                          </button>
                        </>
                      )}
                      <button
                        onClick={() => handleDeleteLeave(l.id)}
                        title="Delete & restore Working"
                        className="p-1 rounded text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
          <div className="flex items-center gap-2 mb-3">
            <History className="w-4 h-4 text-slate-500" />
            <h3 className="text-sm font-semibold text-slate-900">Change Audit Log</h3>
          </div>
          <div className="space-y-2.5 max-h-[380px] overflow-y-auto pr-1">
            {(roster?.changeLogs || []).map((log) => (
              <div key={log.id} className="text-xs border-l-2 border-indigo-400 pl-2.5 py-0.5">
                <div className="font-semibold text-slate-800">{log.action.replace(/_/g, ' ')}</div>
                <div className="text-slate-600">{log.description}</div>
                {log.impactSummary && <div className="text-[11px] text-slate-400 mt-0.5">{log.impactSummary}</div>}
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
