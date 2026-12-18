import React, { useState } from 'react';
import { Users, Building2, Link2, Layers, Calendar, Plus, Trash2 } from 'lucide-react';
import { api } from '../api';
import { CALENDAR_LABELS, DAYS_OF_WEEK, SHIFT_TYPES } from '../constants';

const TABS = [
  { id: 'employees', label: 'Employees', icon: Users },
  { id: 'brands', label: 'Brands & Rules', icon: Building2 },
  { id: 'assignments', label: 'Assignments', icon: Link2 },
  { id: 'pods', label: 'Pods & Leads', icon: Layers },
  { id: 'holidays', label: 'Public Holidays', icon: Calendar },
];

export default function ManageDataView({ pods, employees, brands, processes, assignments, holidays, onRefreshAll }) {
  const [tab, setTab] = useState('employees');
  const [err, setErr] = useState('');

  const run = async (fn, msg) => {
    setErr('');
    try {
      await fn();
      await onRefreshAll(msg);
    } catch (e) {
      setErr(e.message);
    }
  };

  return (
    <div className="space-y-4">
      <div className="bg-white border border-slate-200 rounded-xl p-3 shadow-sm flex flex-wrap gap-1">
        {TABS.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            onClick={() => { setTab(id); setErr(''); }}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium inline-flex items-center gap-1.5 transition ${
              tab === id ? 'bg-indigo-600 text-white' : 'text-slate-600 hover:bg-slate-100'
            }`}
          >
            <Icon className="w-3.5 h-3.5" />
            {label}
          </button>
        ))}
      </div>

      {err && (
        <div className="p-3 rounded-lg bg-rose-50 border border-rose-200 text-xs text-rose-700">{err}</div>
      )}

      {tab === 'employees' && <EmployeesPanel pods={pods} employees={employees} run={run} />}
      {tab === 'brands' && <BrandsRulesPanel pods={pods} brands={brands} processes={processes} run={run} />}
      {tab === 'assignments' && <AssignmentsPanel employees={employees} brands={brands} processes={processes} assignments={assignments} run={run} />}
      {tab === 'pods' && <PodsPanel pods={pods} employees={employees} run={run} />}
      {tab === 'holidays' && <HolidaysPanel holidays={holidays} run={run} />}
    </div>
  );
}

function EmployeesPanel({ pods, employees, run }) {
  const [form, setForm] = useState({
    employeeCode: `EMP-${String(employees.length + 1).padStart(3, '0')}`,
    fullName: '',
    email: '',
    role: 'AGENT',
    podId: pods[0]?.id || '',
    preferredWeeklyOff: 'SUNDAY',
    shiftType: 'DAY',
    skills: 'CS',
    weeklyOffCount: 1,
    active: true,
  });

  const submit = (e) => {
    e.preventDefault();
    run(async () => {
      await api.createEmployee({ ...form, podId: Number(form.podId) });
      setForm({
        ...form,
        employeeCode: `EMP-${String(employees.length + 2).padStart(3, '0')}`,
        fullName: '',
        email: '',
      });
    }, 'Employee added! Regenerate roster to include them.');
  };

  return (
    <div className="space-y-4">
      <form onSubmit={submit} className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
        <h3 className="text-sm font-semibold text-slate-900 mb-3">Add New Employee</h3>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <input required placeholder="Code (e.g. EMP-035)" value={form.employeeCode} onChange={(e) => setForm({ ...form, employeeCode: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
          <input required placeholder="Full Name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
          <input required type="email" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
          <select value={form.podId} onChange={(e) => setForm({ ...form, podId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
            {pods.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
          </select>
          <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
            <option value="AGENT">AGENT</option>
            <option value="SENIOR_AGENT">SENIOR_AGENT</option>
            <option value="POD_LEAD">POD_LEAD</option>
          </select>
          <select value={form.preferredWeeklyOff} onChange={(e) => setForm({ ...form, preferredWeeklyOff: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
            {DAYS_OF_WEEK.map((d) => <option key={d} value={d}>Pref Off: {d}</option>)}
          </select>
          <select value={form.shiftType} onChange={(e) => setForm({ ...form, shiftType: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
            {SHIFT_TYPES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
          <button type="submit" className="text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg px-3 py-2 inline-flex items-center justify-center gap-1">
            <Plus className="w-3.5 h-3.5" /> Add Employee
          </button>
        </div>
      </form>

      <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-x-auto">
        <table className="w-full text-xs">
          <thead className="bg-slate-50 border-b border-slate-200 text-slate-600">
            <tr>
              <th className="text-left px-4 py-2.5">Code</th>
              <th className="text-left px-3 py-2.5">Name</th>
              <th className="text-left px-3 py-2.5">Pod</th>
              <th className="text-left px-3 py-2.5">Role / Shift</th>
              <th className="text-left px-3 py-2.5">Pref. Weekly Off</th>
              <th className="text-left px-3 py-2.5">Brands</th>
              <th className="text-right px-4 py-2.5">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {employees.map((e) => (
              <tr key={e.id} className={`hover:bg-slate-50/70 ${!e.active ? 'opacity-50' : ''}`}>
                <td className="px-4 py-2 font-mono text-slate-600">{e.employeeCode}</td>
                <td className="px-3 py-2">
                  <div className="font-semibold text-slate-900">{e.fullName}</div>
                  <div className="text-[10px] text-slate-500">{e.email}</div>
                </td>
                <td className="px-3 py-2 text-slate-700">{e.podName}</td>
                <td className="px-3 py-2 text-slate-600">{e.role.replace('_', ' ')} · {e.shiftType}</td>
                <td className="px-3 py-2 text-slate-600">{e.preferredWeeklyOff || '—'}</td>
                <td className="px-3 py-2 text-indigo-700 font-medium">{e.brandCodes.length ? e.brandCodes.join(', ') : 'Floater'}</td>
                <td className="px-4 py-2 text-right">
                  {e.active && (
                    <button onClick={() => run(() => api.deleteEmployee(e.id), 'Employee deactivated & rosters re-validated.')} className="p-1 text-slate-400 hover:text-rose-600">
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function BrandsRulesPanel({ pods, brands, processes, run }) {
  const [bForm, setBForm] = useState({ name: '', code: '', podId: pods[0]?.id || '', tier: 'STANDARD', active: true, notes: '' });
  const [rForm, setRForm] = useState({
    brandId: brands[0]?.id || '',
    processTypeId: processes[0]?.id || '',
    operatingCalendar: 'ALWAYS_365',
    minStaffWeekday: 1,
    minStaffSunday: 1,
    minStaffHoliday: 1,
    active: true,
  });

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            run(async () => {
              await api.createBrand({ ...bForm, podId: Number(bForm.podId) });
              setBForm({ ...bForm, name: '', code: '', notes: '' });
            }, 'Brand created.');
          }}
          className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm space-y-3"
        >
          <h3 className="text-sm font-semibold text-slate-900">Add Brand</h3>
          <div className="grid grid-cols-2 gap-2">
            <input required placeholder="Brand Name" value={bForm.name} onChange={(e) => setBForm({ ...bForm, name: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
            <input required placeholder="Code (e.g. NOVA)" value={bForm.code} onChange={(e) => setBForm({ ...bForm, code: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2 uppercase" />
            <select value={bForm.podId} onChange={(e) => setBForm({ ...bForm, podId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
              {pods.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
            <select value={bForm.tier} onChange={(e) => setBForm({ ...bForm, tier: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
              <option value="STANDARD">STANDARD</option>
              <option value="GROWTH">GROWTH</option>
              <option value="ENTERPRISE">ENTERPRISE</option>
            </select>
          </div>
          <button type="submit" className="text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg px-4 py-2 inline-flex items-center gap-1">
            <Plus className="w-3.5 h-3.5" /> Add Brand
          </button>
        </form>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            run(() => api.saveRule({
              ...rForm,
              brandId: Number(rForm.brandId),
              processTypeId: Number(rForm.processTypeId),
              minStaffWeekday: Number(rForm.minStaffWeekday),
              minStaffSunday: Number(rForm.minStaffSunday),
              minStaffHoliday: Number(rForm.minStaffHoliday),
            }), 'Brand operating rule saved & rosters re-validated.');
          }}
          className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm space-y-3"
        >
          <h3 className="text-sm font-semibold text-slate-900">Configure Brand Operating Rule</h3>
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
            <select value={rForm.brandId} onChange={(e) => setRForm({ ...rForm, brandId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2 py-2">
              {brands.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
            </select>
            <select value={rForm.processTypeId} onChange={(e) => setRForm({ ...rForm, processTypeId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2 py-2">
              {processes.map((p) => <option key={p.id} value={p.id}>{p.code} — {p.name}</option>)}
            </select>
            <select value={rForm.operatingCalendar} onChange={(e) => setRForm({ ...rForm, operatingCalendar: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2 py-2 col-span-2 sm:col-span-1">
              {Object.entries(CALENDAR_LABELS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </select>
            <label className="text-[11px] text-slate-600">Min Weekday
              <input type="number" min="0" value={rForm.minStaffWeekday} onChange={(e) => setRForm({ ...rForm, minStaffWeekday: e.target.value })} className="w-full mt-0.5 text-xs border border-slate-300 rounded-lg px-2 py-1.5" />
            </label>
            <label className="text-[11px] text-slate-600">Min Sunday
              <input type="number" min="0" value={rForm.minStaffSunday} onChange={(e) => setRForm({ ...rForm, minStaffSunday: e.target.value })} className="w-full mt-0.5 text-xs border border-slate-300 rounded-lg px-2 py-1.5" />
            </label>
            <label className="text-[11px] text-slate-600">Min Holiday
              <input type="number" min="0" value={rForm.minStaffHoliday} onChange={(e) => setRForm({ ...rForm, minStaffHoliday: e.target.value })} className="w-full mt-0.5 text-xs border border-slate-300 rounded-lg px-2 py-1.5" />
            </label>
          </div>
          <button type="submit" className="text-xs font-semibold bg-slate-900 hover:bg-slate-800 text-white rounded-lg px-4 py-2">
            Save Rule &amp; Re-validate
          </button>
        </form>
      </div>

      <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-x-auto">
        <table className="w-full text-xs">
          <thead className="bg-slate-50 border-b border-slate-200 text-slate-600">
            <tr>
              <th className="text-left px-4 py-2.5">Brand</th>
              <th className="text-left px-3 py-2.5">Pod / Tier</th>
              <th className="text-left px-3 py-2.5">Staffing Model</th>
              <th className="text-left px-3 py-2.5">Configured Process Rules</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {brands.map((b) => (
              <tr key={b.id} className="hover:bg-slate-50/70">
                <td className="px-4 py-2.5">
                  <div className="font-semibold text-slate-900">{b.name}</div>
                  <div className="text-[10px] text-slate-500">{b.code}</div>
                </td>
                <td className="px-3 py-2.5 text-slate-700">{b.podName} · {b.tier}</td>
                <td className="px-3 py-2.5">
                  <span className={`text-[10px] font-semibold px-2 py-0.5 rounded-full ${b.singleResourceBrand ? 'bg-amber-50 text-amber-800 border border-amber-200' : 'bg-sky-50 text-sky-700 border border-sky-200'}`}>
                    {b.singleResourceBrand ? 'Single-Resource' : `Multi (${b.assignedEmployeeCount})`}
                  </span>
                </td>
                <td className="px-3 py-2.5">
                  <div className="flex flex-wrap gap-1.5">
                    {b.rules.map((r) => (
                      <span key={r.id} className="inline-flex items-center gap-1 text-[10px] px-2 py-0.5 rounded border border-slate-200 bg-slate-50 text-slate-700">
                        <span className="font-bold" style={{ color: r.processColor }}>{r.processCode}</span>
                        <span>{CALENDAR_LABELS[r.operatingCalendar]}</span>
                        <span className="text-slate-400">({r.minStaffWeekday}/{r.minStaffSunday}/{r.minStaffHoliday})</span>
                        <button onClick={() => run(() => api.deleteRule(r.id), 'Rule removed & rosters re-validated.')} className="text-slate-400 hover:text-rose-600 ml-0.5">×</button>
                      </span>
                    ))}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function AssignmentsPanel({ employees, brands, processes, assignments, run }) {
  const [form, setForm] = useState({
    employeeId: employees[0]?.id || '',
    brandId: brands[0]?.id || '',
    processTypeId: processes[0]?.id || '',
    primaryAssignment: true,
    shiftType: 'DAY',
    active: true,
  });

  return (
    <div className="space-y-4">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          run(() => api.saveAssignment({
            ...form,
            employeeId: Number(form.employeeId),
            brandId: Number(form.brandId),
            processTypeId: Number(form.processTypeId),
          }), 'Assignment saved & rosters re-validated.');
        }}
        className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm"
      >
        <h3 className="text-sm font-semibold text-slate-900 mb-3">Assign Employee to Brand &amp; Process</h3>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
          <select value={form.employeeId} onChange={(e) => setForm({ ...form, employeeId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2.5 py-2">
            {employees.filter((e) => e.active).map((e) => <option key={e.id} value={e.id}>{e.fullName} ({e.employeeCode})</option>)}
          </select>
          <select value={form.brandId} onChange={(e) => setForm({ ...form, brandId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2.5 py-2">
            {brands.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
          </select>
          <select value={form.processTypeId} onChange={(e) => setForm({ ...form, processTypeId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2.5 py-2">
            {processes.map((p) => <option key={p.id} value={p.id}>{p.code} — {p.name}</option>)}
          </select>
          <select value={form.shiftType} onChange={(e) => setForm({ ...form, shiftType: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-2.5 py-2">
            {SHIFT_TYPES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
          <button type="submit" className="text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg px-3 py-2 inline-flex items-center justify-center gap-1">
            <Plus className="w-3.5 h-3.5" /> Assign
          </button>
        </div>
      </form>

      <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-x-auto max-h-[480px]">
        <table className="w-full text-xs">
          <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 sticky top-0">
            <tr>
              <th className="text-left px-4 py-2.5">Brand</th>
              <th className="text-left px-3 py-2.5">Process</th>
              <th className="text-left px-3 py-2.5">Employee</th>
              <th className="text-left px-3 py-2.5">Shift</th>
              <th className="text-right px-4 py-2.5">Remove</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {assignments.map((a) => (
              <tr key={a.id} className="hover:bg-slate-50/70">
                <td className="px-4 py-2 font-semibold text-slate-900">{a.brandName}</td>
                <td className="px-3 py-2">
                  <span className="text-[10px] font-bold px-2 py-0.5 rounded text-white" style={{ backgroundColor: a.processColor }}>{a.processCode}</span>
                </td>
                <td className="px-3 py-2 text-slate-700">{a.employeeName} <span className="text-slate-400">({a.employeeCode})</span></td>
                <td className="px-3 py-2 text-slate-600">{a.shiftType}</td>
                <td className="px-4 py-2 text-right">
                  <button onClick={() => run(() => api.deleteAssignment(a.id), 'Assignment removed & rosters re-validated.')} className="p-1 text-slate-400 hover:text-rose-600">
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function PodsPanel({ pods, employees, run }) {
  const [form, setForm] = useState({ name: '', description: '', leadEmployeeId: '', color: '#0ea5e9' });

  return (
    <div className="space-y-4">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          run(async () => {
            await api.createPod({ ...form, leadEmployeeId: form.leadEmployeeId ? Number(form.leadEmployeeId) : null });
            setForm({ name: '', description: '', leadEmployeeId: '', color: '#0ea5e9' });
          }, 'Pod created.');
        }}
        className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm grid grid-cols-1 sm:grid-cols-4 gap-3"
      >
        <input required placeholder="Pod Name (e.g. Pod Epsilon)" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
        <input placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
        <select value={form.leadEmployeeId} onChange={(e) => setForm({ ...form, leadEmployeeId: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
          <option value="">Select Pod Lead...</option>
          {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName}</option>)}
        </select>
        <button type="submit" className="text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg px-3 py-2">Add Pod</button>
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {pods.map((p) => (
          <div key={p.id} className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm">
            <div className="flex items-center gap-2 mb-1">
              <span className="w-3 h-3 rounded-full" style={{ backgroundColor: p.color }} />
              <h4 className="font-semibold text-sm text-slate-900">{p.name}</h4>
            </div>
            <p className="text-xs text-slate-500 mb-3">{p.description}</p>
            <div className="text-xs text-slate-700">Lead: <span className="font-semibold">{p.leadEmployeeName}</span></div>
            <div className="text-[11px] text-slate-500 mt-1">{p.employeeCount} employees · {p.brandCount} brands</div>
          </div>
        ))}
      </div>
    </div>
  );
}

function HolidaysPanel({ holidays, run }) {
  const [form, setForm] = useState({ holidayDate: '2026-12-31', name: '', holidayType: 'REGIONAL' });

  return (
    <div className="space-y-4">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          run(async () => {
            await api.createHoliday(form);
            setForm({ holidayDate: '2027-02-01', name: '', holidayType: 'NATIONAL' });
          }, 'Public holiday added & rosters re-validated.');
        }}
        className="bg-white border border-slate-200 rounded-xl p-4 shadow-sm grid grid-cols-1 sm:grid-cols-4 gap-3"
      >
        <input required type="date" value={form.holidayDate} onChange={(e) => setForm({ ...form, holidayDate: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
        <input required placeholder="Holiday Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2" />
        <select value={form.holidayType} onChange={(e) => setForm({ ...form, holidayType: e.target.value })} className="text-xs border border-slate-300 rounded-lg px-3 py-2">
          <option value="NATIONAL">NATIONAL</option>
          <option value="REGIONAL">REGIONAL</option>
          <option value="OPTIONAL">OPTIONAL</option>
        </select>
        <button type="submit" className="text-xs font-semibold bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg px-3 py-2">Add Holiday</button>
      </form>

      <div className="bg-white border border-slate-200 rounded-xl shadow-sm overflow-hidden">
        <table className="w-full text-xs">
          <thead className="bg-slate-50 border-b border-slate-200 text-slate-600">
            <tr>
              <th className="text-left px-4 py-2.5">Date</th>
              <th className="text-left px-3 py-2.5">Holiday</th>
              <th className="text-left px-3 py-2.5">Type</th>
              <th className="text-right px-4 py-2.5">Remove</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {holidays.map((h) => (
              <tr key={h.id} className="hover:bg-slate-50/70">
                <td className="px-4 py-2 font-mono text-slate-700">{h.holidayDate}</td>
                <td className="px-3 py-2 font-semibold text-slate-900">{h.name}</td>
                <td className="px-3 py-2 text-slate-600">{h.holidayType}</td>
                <td className="px-4 py-2 text-right">
                  <button onClick={() => run(() => api.deleteHoliday(h.id), 'Holiday removed & rosters re-validated.')} className="p-1 text-slate-400 hover:text-rose-600">
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
