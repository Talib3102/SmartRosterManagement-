import React, { useState } from 'react';
import { ShieldAlert, Sparkles, CheckCircle2, Info, Filter } from 'lucide-react';

export default function ConflictsView({ roster, onAssignBackup, busy }) {
  const [severityFilter, setSeverityFilter] = useState('ALL');
  const [typeFilter, setTypeFilter] = useState('ALL');

  if (!roster) return null;
  const conflicts = roster.conflicts || [];
  const types = Array.from(new Set(conflicts.map((c) => c.conflictType)));

  const filtered = conflicts.filter((c) => {
    if (severityFilter !== 'ALL' && c.severity !== severityFilter) return false;
    if (typeFilter !== 'ALL' && c.conflictType !== typeFilter) return false;
    return true;
  });

  const mandatoryCount = conflicts.filter((c) => c.severity === 'MANDATORY').length;
  const prefCount = conflicts.filter((c) => c.severity === 'PREFERENCE').length;

  return (
    <div className="space-y-4">
      <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <Filter className="w-4 h-4 text-slate-400" />
          <button
            onClick={() => setSeverityFilter('ALL')}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium ${severityFilter === 'ALL' ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-700'}`}
          >
            All ({conflicts.length})
          </button>
          <button
            onClick={() => setSeverityFilter('MANDATORY')}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium ${severityFilter === 'MANDATORY' ? 'bg-rose-600 text-white' : 'bg-rose-50 text-rose-700'}`}
          >
            Mandatory ({mandatoryCount})
          </button>
          <button
            onClick={() => setSeverityFilter('PREFERENCE')}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium ${severityFilter === 'PREFERENCE' ? 'bg-amber-600 text-white' : 'bg-amber-50 text-amber-700'}`}
          >
            Preferences &amp; Notices ({prefCount})
          </button>
        </div>
        <select
          value={typeFilter}
          onChange={(e) => setTypeFilter(e.target.value)}
          className="text-xs border border-slate-200 rounded-lg px-2.5 py-1.5 bg-slate-50"
        >
          <option value="ALL">All Types</option>
          {types.map((t) => (
            <option key={t} value={t}>{t.replace(/_/g, ' ')}</option>
          ))}
        </select>
      </div>

      {filtered.length === 0 ? (
        <div className="bg-white border border-emerald-200 rounded-xl p-8 text-center shadow-sm">
          <CheckCircle2 className="w-10 h-10 text-emerald-500 mx-auto mb-2" />
          <h3 className="text-base font-semibold text-slate-900">No Matching Conflicts</h3>
          <p className="text-xs text-slate-500 mt-1">All selected rules and coverage constraints are satisfied.</p>
        </div>
      ) : (
        <div className="space-y-3">
          {filtered.map((c) => {
            const isMandatory = c.severity === 'MANDATORY';
            return (
              <div
                key={c.id}
                className={`bg-white border rounded-xl p-4 shadow-sm ${
                  isMandatory ? 'border-rose-200' : 'border-amber-200'
                }`}
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="space-y-1 flex-1 min-w-[260px]">
                    <div className="flex flex-wrap items-center gap-2">
                      <span
                        className={`inline-flex items-center gap-1 text-[10px] font-bold uppercase tracking-wide px-2 py-0.5 rounded-full ${
                          isMandatory ? 'bg-rose-600 text-white' : 'bg-amber-100 text-amber-800'
                        }`}
                      >
                        {isMandatory ? <ShieldAlert className="w-3 h-3" /> : <Info className="w-3 h-3" />}
                        {c.severity}
                      </span>
                      <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-slate-100 text-slate-700">
                        {c.conflictType.replace(/_/g, ' ')}
                      </span>
                      <span className="text-xs font-medium text-slate-600">{c.conflictDate}</span>
                      {c.brandName && (
                        <span className="text-xs font-semibold text-indigo-700">
                          {c.brandName} · {c.processCode} ({c.availableCount}/{c.requiredCount})
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-slate-800 font-medium">{c.message}</p>
                    <p className="text-xs text-slate-500">Suggested fix: {c.suggestedResolution}</p>
                  </div>
                </div>

                {c.backupCandidates?.length > 0 && (
                  <div className="mt-3 pt-3 border-t border-slate-100">
                    <div className="text-[11px] font-semibold text-slate-500 uppercase tracking-wide mb-2 flex items-center gap-1">
                      <Sparkles className="w-3 h-3 text-indigo-500" /> Recommended Backup Employees (one-click assign)
                    </div>
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2">
                      {c.backupCandidates.map((cand) => (
                        <div
                          key={cand.employeeId}
                          className="border border-slate-200 rounded-lg p-2.5 bg-slate-50/70 flex flex-col justify-between gap-2"
                        >
                          <div>
                            <div className="flex items-center justify-between gap-1">
                              <span className="text-xs font-semibold text-slate-900 truncate">{cand.fullName}</span>
                              <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-indigo-100 text-indigo-700">
                                {cand.score}%
                              </span>
                            </div>
                            <div className="text-[10px] text-slate-500 mt-0.5">{cand.podName} · {cand.currentStatus}</div>
                            <div className="text-[10px] text-slate-600 mt-1">{cand.reason}</div>
                          </div>
                          <button
                            disabled={busy}
                            onClick={() =>
                              onAssignBackup({
                                backupEmployeeId: cand.employeeId,
                                date: c.conflictDate,
                                brandId: c.brandId,
                                processTypeId: c.processTypeId,
                                note: `Assigned backup for ${c.brandCode} (${c.processCode})`,
                              })
                            }
                            className="w-full text-[11px] font-semibold py-1.5 rounded-md bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50"
                          >
                            Assign Cover
                          </button>
                        </div>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
