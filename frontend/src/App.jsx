import React, { useCallback, useEffect, useState } from 'react';
import {
  LayoutDashboard, CalendarDays, ShieldAlert, CalendarClock, Database,
  RefreshCw, CheckCircle2, Download, Send, AlertTriangle, Loader2
} from 'lucide-react';
import { api } from './api';
import { MONTHS } from './constants';
import OverviewView from './components/OverviewView';
import RosterViews from './components/RosterViews';
import ConflictsView from './components/ConflictsView';
import ChangeImpactView from './components/ChangeImpactView';
import ManageDataView from './components/ManageDataView';

const NAV = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'roster', label: 'Roster Views', icon: CalendarDays },
  { id: 'conflicts', label: 'Conflicts & Fix', icon: ShieldAlert },
  { id: 'changes', label: 'Change Impact Lab', icon: CalendarClock },
  { id: 'manage', label: 'Manage Data', icon: Database },
];

export default function App() {
  const [nav, setNav] = useState('overview');
  const [rosterSubTab, setRosterSubTab] = useState('company');
  const [year, setYear] = useState(2026);
  const [month, setMonth] = useState(12);

  const [roster, setRoster] = useState(null);
  const [overview, setOverview] = useState(null);
  const [pods, setPods] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [brands, setBrands] = useState([]);
  const [processes, setProcesses] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [holidays, setHolidays] = useState([]);
  const [leaves, setLeaves] = useState([]);

  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [toast, setToast] = useState(null);

  const showToast = (message, tone = 'success') => {
    setToast({ message, tone });
    setTimeout(() => setToast(null), 4000);
  };

  const loadAll = useCallback(async (targetYear = year, targetMonth = month, toastMsg = null) => {
    try {
      const [podsRes, empsRes, brandsRes, procsRes, assignsRes, holsRes, leavesRes] = await Promise.all([
        api.listPods(),
        api.listEmployees(),
        api.listBrands(),
        api.listProcesses(),
        api.listAssignments(),
        api.listHolidays(),
        api.listLeaves(),
      ]);
      setPods(podsRes);
      setEmployees(empsRes);
      setBrands(brandsRes);
      setProcesses(procsRes);
      setAssignments(assignsRes);
      setHolidays(holsRes);
      setLeaves(leavesRes);

      let rosterRes;
      try {
        rosterRes = await api.getRosterByMonth(targetYear, targetMonth);
      } catch {
        // Generate automatically if month doesn't exist yet
        rosterRes = await api.generateRoster(targetYear, targetMonth, false);
      }
      setRoster(rosterRes);
      const ov = await api.getOverview(rosterRes.summary.id);
      setOverview(ov);
      if (toastMsg) showToast(toastMsg, 'success');
    } catch (err) {
      showToast(err.message || 'Failed to load data', 'error');
    } finally {
      setLoading(false);
    }
  }, [year, month]);

  useEffect(() => {
    loadAll(year, month);
  }, [year, month]);

  const handleNavigate = (page, subTab = null) => {
    setNav(page);
    if (subTab) setRosterSubTab(subTab);
  };

  const handleGenerate = async (preserveOverrides = true) => {
    setBusy(true);
    try {
      const r = await api.generateRoster(year, month, preserveOverrides);
      setRoster(r);
      const ov = await api.getOverview(r.summary.id);
      setOverview(ov);
      showToast(`Generated ${r.summary.name} roster (${r.summary.mandatoryConflictCount} mandatory conflicts).`);
    } catch (err) {
      showToast(err.message, 'error');
    } finally {
      setBusy(false);
    }
  };

  const handlePublish = async () => {
    if (!roster) return;
    setBusy(true);
    try {
      await api.publishRoster(roster.summary.id);
      await loadAll(year, month, `${roster.summary.name} roster published!`);
    } catch (err) {
      showToast(err.message, 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleEditEntry = async (payload) => {
    if (!roster) return;
    setBusy(true);
    try {
      const updated = await api.updateRosterEntry(roster.summary.id, payload);
      setRoster(updated);
      const ov = await api.getOverview(updated.summary.id);
      setOverview(ov);
      showToast(`Updated & re-validated (${updated.summary.mandatoryConflictCount} mandatory conflicts).`);
    } catch (err) {
      showToast(err.message, 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleAssignBackup = async (payload) => {
    if (!roster) return;
    setBusy(true);
    try {
      const updated = await api.applyBackup(roster.summary.id, payload);
      setRoster(updated);
      const ov = await api.getOverview(updated.summary.id);
      setOverview(ov);
      showToast(`Backup assigned & re-validated! (${updated.summary.mandatoryConflictCount} mandatory conflicts left).`);
    } catch (err) {
      showToast(err.message, 'error');
    } finally {
      setBusy(false);
    }
  };

  const mandatoryCount = roster?.summary?.mandatoryConflictCount ?? 0;

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Sidebar */}
      <aside className="w-60 shrink-0 bg-slate-900 text-slate-200 hidden md:flex flex-col border-r border-slate-800">
        <div className="px-5 py-5 border-b border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-indigo-500 flex items-center justify-center font-bold text-white text-sm">
              SR
            </div>
            <div>
              <h1 className="font-bold text-white text-sm leading-tight">SmartRoster</h1>
              <p className="text-[11px] text-slate-400">D2C Ops Scheduler</p>
            </div>
          </div>
        </div>

        <nav className="p-3 space-y-1 flex-1">
          {NAV.map(({ id, label, icon: Icon }) => (
            <button
              key={id}
              onClick={() => setNav(id)}
              className={`w-full flex items-center justify-between px-3 py-2.5 rounded-lg text-xs font-medium transition ${
                nav === id
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'text-slate-300 hover:bg-slate-800 hover:text-white'
              }`}
            >
              <span className="flex items-center gap-2.5">
                <Icon className="w-4 h-4" />
                {label}
              </span>
              {id === 'conflicts' && mandatoryCount > 0 && (
                <span className="text-[10px] font-bold px-1.5 py-0.5 rounded-full bg-rose-500 text-white">
                  {mandatoryCount}
                </span>
              )}
            </button>
          ))}
        </nav>

        <div className="p-4 border-t border-slate-800 text-[11px] text-slate-400 space-y-1">
          <div className="font-semibold text-slate-300">Spring Boot · MySQL · React</div>
          <div>Deterministic constraint engine</div>
          <div>Zero-login Ops Manager demo</div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Bar */}
        <header className="sticky top-0 z-30 bg-white border-b border-slate-200 px-5 py-3 flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2.5">
            <select
              value={month}
              onChange={(e) => setMonth(Number(e.target.value))}
              className="text-xs font-semibold border border-slate-300 rounded-lg px-2.5 py-1.5 bg-slate-50"
            >
              {MONTHS.map((m, i) => (
                <option key={m} value={i + 1}>{m}</option>
              ))}
            </select>
            <select
              value={year}
              onChange={(e) => setYear(Number(e.target.value))}
              className="text-xs font-semibold border border-slate-300 rounded-lg px-2.5 py-1.5 bg-slate-50"
            >
              {[2026, 2027].map((y) => (
                <option key={y} value={y}>{y}</option>
              ))}
            </select>

            {roster?.summary && (
              <span
                className={`text-[11px] font-semibold px-2.5 py-1 rounded-full border ${
                  roster.summary.status === 'PUBLISHED'
                    ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                    : 'bg-slate-100 text-slate-700 border-slate-200'
                }`}
              >
                {roster.summary.status}
              </span>
            )}

            {roster?.summary && (
              <button
                onClick={() => setNav('conflicts')}
                className={`text-[11px] font-semibold px-2.5 py-1 rounded-full inline-flex items-center gap-1 ${
                  mandatoryCount === 0 ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700 border border-rose-200'
                }`}
              >
                {mandatoryCount === 0 ? (
                  <>
                    <CheckCircle2 className="w-3.5 h-3.5" /> Valid Roster
                  </>
                ) : (
                  <>
                    <AlertTriangle className="w-3.5 h-3.5" /> {mandatoryCount} Mandatory · {roster.summary.preferenceConflictCount} Pref.
                  </>
                )}
              </button>
            )}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              disabled={busy}
              onClick={() => handleGenerate(true)}
              className="text-xs font-semibold px-3 py-1.5 rounded-lg bg-slate-900 hover:bg-slate-800 text-white inline-flex items-center gap-1.5 disabled:opacity-50"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${busy ? 'animate-spin' : ''}`} />
              Generate Roster
            </button>
            {roster?.summary && (
              <>
                <button
                  disabled={busy}
                  onClick={handlePublish}
                  className="text-xs font-semibold px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 text-white inline-flex items-center gap-1.5 disabled:opacity-50"
                >
                  <Send className="w-3.5 h-3.5" />
                  Publish
                </button>
                <a
                  href={api.exportCsvUrl(roster.summary.id)}
                  className="text-xs font-semibold px-3 py-1.5 rounded-lg border border-slate-300 text-slate-700 hover:bg-slate-50 inline-flex items-center gap-1.5"
                >
                  <Download className="w-3.5 h-3.5" />
                  CSV
                </a>
              </>
            )}
          </div>
        </header>

        {/* Mobile nav */}
        <div className="md:hidden flex overflow-x-auto gap-1 px-3 py-2 bg-slate-900 text-white">
          {NAV.map(({ id, label }) => (
            <button
              key={id}
              onClick={() => setNav(id)}
              className={`shrink-0 text-xs px-3 py-1.5 rounded-lg ${nav === id ? 'bg-indigo-600' : 'text-slate-300'}`}
            >
              {label}
            </button>
          ))}
        </div>

        {/* Toast Notification */}
        {toast && (
          <div className="fixed bottom-5 right-5 z-50">
            <div
              className={`px-4 py-2.5 rounded-xl shadow-lg text-xs font-semibold border ${
                toast.tone === 'error'
                  ? 'bg-rose-600 text-white border-rose-700'
                  : 'bg-slate-900 text-white border-slate-800'
              }`}
            >
              {toast.message}
            </div>
          </div>
        )}

        {/* Body */}
        <main className="flex-1 p-5 max-w-[1600px] w-full mx-auto">
          {loading ? (
            <div className="flex flex-col items-center justify-center py-24 text-slate-500">
              <Loader2 className="w-8 h-8 animate-spin text-indigo-600 mb-3" />
              <p className="text-sm font-medium">Loading roster engine &amp; coverage rules...</p>
            </div>
          ) : (
            <>
              {nav === 'overview' && (
                <OverviewView
                  overview={overview}
                  onNavigate={handleNavigate}
                  onAssignBackup={handleAssignBackup}
                  busy={busy}
                />
              )}
              {nav === 'roster' && (
                <RosterViews
                  roster={roster}
                  activeSubTab={rosterSubTab}
                  setActiveSubTab={setRosterSubTab}
                  onEditEntry={handleEditEntry}
                  busy={busy}
                />
              )}
              {nav === 'conflicts' && (
                <ConflictsView
                  roster={roster}
                  onAssignBackup={handleAssignBackup}
                  busy={busy}
                />
              )}
              {nav === 'changes' && (
                <ChangeImpactView
                  roster={roster}
                  employees={employees}
                  leaves={leaves}
                  onRefreshAll={(msg) => loadAll(year, month, msg)}
                  onAssignBackup={handleAssignBackup}
                  busy={busy}
                />
              )}
              {nav === 'manage' && (
                <ManageDataView
                  pods={pods}
                  employees={employees}
                  brands={brands}
                  processes={processes}
                  assignments={assignments}
                  holidays={holidays}
                  onRefreshAll={(msg) => loadAll(year, month, msg)}
                />
              )}
            </>
          )}
        </main>
      </div>
    </div>
  );
}
