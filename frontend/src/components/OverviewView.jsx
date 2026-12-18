import React from 'react';
import {
  Users, Building2, AlertTriangle, CheckCircle2, ShieldAlert, Sparkles, ArrowRight, History, CalendarClock
} from 'lucide-react';

export default function OverviewView({ overview, onNavigate, onAssignBackup, busy }) {
  if (!overview) return null;
  const { currentRoster: s, podStats, topConflicts, recentLogs, pendingLeaveCount, approvedLeaveCount } = overview;
  const soloPct = s.totalBrands ? Math.round((s.singleResourceBrands / s.totalBrands) * 100) : 0;

  return (
    <div className="space-y-6">
      {/* KPI Strip */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <KpiCard
          title="Coverage Health"
          value={`${s.coveragePercent.toFixed(1)}%`}
          subtitle={`${s.coveredSlots} / ${s.totalRequiredSlots} required slots met`}
          icon={CheckCircle2}
          tone={s.coveragePercent >= 98 ? 'emerald' : s.coveragePercent >= 90 ? 'amber' : 'rose'}
        />
        <KpiCard
          title="Mandatory Conflicts"
          value={s.mandatoryConflictCount}
          subtitle={`${s.preferenceConflictCount} soft preference notice(s)`}
          icon={ShieldAlert}
          tone={s.mandatoryConflictCount === 0 ? 'emerald' : 'rose'}
          onClick={() => onNavigate('conflicts')}
        />
        <KpiCard
          title="Active Team"
          value={s.totalEmployees}
          subtitle={`${approvedLeaveCount} approved · ${pendingLeaveCount} pending leaves`}
          icon={Users}
          tone="indigo"
          onClick={() => onNavigate('manage')}
        />
        <KpiCard
          title="Brand Split (80/20)"
          value={`${s.totalBrands} Brands`}
          subtitle={`${s.singleResourceBrands} solo (${soloPct}%) · ${s.multiEmployeeBrands} multi-staff`}
          icon={Building2}
          tone="sky"
          onClick={() => onNavigate('roster', 'brand')}
        />
      </div>

      {/* Pod Coverage Grid */}
      <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-base font-semibold text-slate-900">Operational Pod Health</h2>
            <p className="text-xs text-slate-500">Coverage rate, solo-brand risk, and conflicts under each pod lead</p>
          </div>
          <button
            onClick={() => onNavigate('roster', 'pod')}
            className="text-xs font-medium text-indigo-600 hover:text-indigo-700 inline-flex items-center gap-1"
          >
            Open Pod View <ArrowRight className="w-3.5 h-3.5" />
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
          {podStats.map((pod) => (
            <div key={pod.podId} className="border border-slate-200 rounded-lg p-4 hover:border-slate-300 transition">
              <div className="flex items-center justify-between mb-2">
                <div className="flex items-center gap-2">
                  <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: pod.color }} />
                  <h3 className="font-semibold text-sm text-slate-900">{pod.podName}</h3>
                </div>
                <span
                  className={`text-xs font-semibold px-2 py-0.5 rounded-full ${
                    pod.mandatoryConflicts === 0
                      ? 'bg-emerald-50 text-emerald-700'
                      : 'bg-rose-50 text-rose-700'
                  }`}
                >
                  {pod.mandatoryConflicts === 0 ? 'Clear' : `${pod.mandatoryConflicts} conflict${pod.mandatoryConflicts > 1 ? 's' : ''}`}
                </span>
              </div>
              <p className="text-xs text-slate-500 mb-3">Lead: <span className="font-medium text-slate-700">{pod.leadName}</span></p>
              <div className="flex items-center justify-between text-xs mb-1">
                <span className="text-slate-600">Coverage</span>
                <span className="font-semibold text-slate-900">{pod.coveragePercent.toFixed(1)}%</span>
              </div>
              <div className="w-full h-2 bg-slate-100 rounded-full overflow-hidden mb-3">
                <div
                  className={`h-full rounded-full transition-all ${
                    pod.coveragePercent >= 98 ? 'bg-emerald-500' : pod.coveragePercent >= 90 ? 'bg-amber-500' : 'bg-rose-500'
                  }`}
                  style={{ width: `${Math.min(100, pod.coveragePercent)}%` }}
                />
              </div>
              <div className="flex items-center justify-between text-xs text-slate-500">
                <span>{pod.employeeCount} employees</span>
                <span>{pod.brandCount} brands ({pod.singleResourceBrands} solo)</span>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Conflicts + Activity */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 text-rose-600" />
              <h2 className="text-base font-semibold text-slate-900">Action Required — Coverage Gaps</h2>
            </div>
            <button
              onClick={() => onNavigate('conflicts')}
              className="text-xs font-medium text-indigo-600 hover:text-indigo-700 inline-flex items-center gap-1"
            >
              Resolve All ({s.mandatoryConflictCount}) <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          {topConflicts.length === 0 ? (
            <div className="flex items-center gap-3 p-4 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm">
              <CheckCircle2 className="w-5 h-5 shrink-0" />
              All brand and process coverage rules are fully satisfied for {s.name}!
            </div>
          ) : (
            <div className="space-y-3">
              {topConflicts.map((c) => (
                <div key={c.id} className="p-3.5 rounded-lg border border-rose-200 bg-rose-50/40">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2 mb-1">
                        <span className="text-[11px] font-semibold uppercase tracking-wide px-1.5 py-0.5 rounded bg-rose-600 text-white">
                          {c.conflictType.replace(/_/g, ' ')}
                        </span>
                        <span className="text-xs font-medium text-slate-700">{c.conflictDate}</span>
                        {c.brandCode && (
                          <span className="text-xs font-semibold text-slate-900">{c.brandName} · {c.processCode}</span>
                        )}
                      </div>
                      <p className="text-xs text-slate-700">{c.message}</p>
                    </div>
                    {c.backupCandidates?.length > 0 && (
                      <button
                        disabled={busy}
                        onClick={() =>
                          onAssignBackup({
                            backupEmployeeId: c.backupCandidates[0].employeeId,
                            date: c.conflictDate,
                            brandId: c.brandId,
                            processTypeId: c.processTypeId,
                            note: `Quick cover for ${c.brandCode} (${c.processCode})`,
                          })
                        }
                        className="shrink-0 text-xs font-medium px-2.5 py-1.5 rounded-md bg-indigo-600 hover:bg-indigo-700 text-white disabled:opacity-50 inline-flex items-center gap-1"
                        title={c.backupCandidates[0].reason}
                      >
                        <Sparkles className="w-3 h-3" />
                        Assign {c.backupCandidates[0].fullName.split(' ')[0]}
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Change Log + Quick Demo Shortcut */}
        <div className="space-y-4">
          <div className="bg-gradient-to-br from-indigo-600 to-violet-600 rounded-xl p-5 text-white shadow-sm">
            <div className="flex items-center gap-2 mb-2">
              <CalendarClock className="w-4 h-4 text-indigo-100" />
              <h3 className="font-semibold text-sm">Test Dynamic Changes</h3>
            </div>
            <p className="text-xs text-indigo-100 mb-3 leading-relaxed">
              Simulate a solo brand manager or 1-of-3 team member going on leave and watch live conflict detection + backup recommendations.
            </p>
            <button
              onClick={() => onNavigate('changes')}
              className="w-full py-2 px-3 rounded-lg bg-white text-indigo-700 font-semibold text-xs hover:bg-indigo-50 transition"
            >
              Open Change Impact Lab →
            </button>
          </div>

          <div className="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
            <div className="flex items-center gap-2 mb-3">
              <History className="w-4 h-4 text-slate-500" />
              <h3 className="text-sm font-semibold text-slate-900">Recent Audit Log</h3>
            </div>
            <div className="space-y-2.5 max-h-64 overflow-y-auto pr-1">
              {recentLogs.length === 0 ? (
                <p className="text-xs text-slate-400">No changes logged yet.</p>
              ) : (
                recentLogs.slice(0, 8).map((log) => (
                  <div key={log.id} className="text-xs border-l-2 border-indigo-300 pl-2.5 py-0.5">
                    <div className="font-semibold text-slate-800">{log.action.replace(/_/g, ' ')}</div>
                    <div className="text-slate-600">{log.description}</div>
                    {log.impactSummary && <div className="text-[11px] text-slate-400 mt-0.5">{log.impactSummary}</div>}
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function KpiCard({ title, value, subtitle, icon: Icon, tone, onClick }) {
  const styles = {
    emerald: 'bg-emerald-50 text-emerald-700',
    rose: 'bg-rose-50 text-rose-700',
    amber: 'bg-amber-50 text-amber-700',
    indigo: 'bg-indigo-50 text-indigo-700',
    sky: 'bg-sky-50 text-sky-700',
  }[tone] || 'bg-slate-100 text-slate-700';

  return (
    <div
      onClick={onClick}
      className={`bg-white border border-slate-200 rounded-xl p-4 shadow-sm ${onClick ? 'cursor-pointer hover:border-indigo-300 transition' : ''}`}
    >
      <div className="flex items-start justify-between">
        <div>
          <p className="text-xs font-medium text-slate-500">{title}</p>
          <p className="text-2xl font-bold text-slate-900 mt-1">{value}</p>
          <p className="text-xs text-slate-500 mt-1">{subtitle}</p>
        </div>
        <div className={`p-2 rounded-lg ${styles}`}>
          <Icon className="w-5 h-5" />
        </div>
      </div>
    </div>
  );
}
