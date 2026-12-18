export const DAY_STATUS_META = {
  WORKING: { code: 'W', label: 'Working', bg: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500' },
  WEEKLY_OFF: { code: 'WO', label: 'Weekly Off', bg: 'bg-slate-100 text-slate-600 border-slate-200', dot: 'bg-slate-400' },
  PUBLIC_HOLIDAY: { code: 'PH', label: 'Public Holiday', bg: 'bg-indigo-50 text-indigo-700 border-indigo-200', dot: 'bg-indigo-500' },
  PLANNED_LEAVE: { code: 'PL', label: 'Planned Leave', bg: 'bg-amber-50 text-amber-800 border-amber-200', dot: 'bg-amber-500' },
  COMP_OFF: { code: 'CO', label: 'Comp-Off', bg: 'bg-sky-50 text-sky-700 border-sky-200', dot: 'bg-sky-500' },
  SICK_LEAVE: { code: 'SL', label: 'Sick Leave', bg: 'bg-rose-50 text-rose-700 border-rose-200', dot: 'bg-rose-500' },
  UNAVAILABLE: { code: 'UA', label: 'Unavailable', bg: 'bg-red-100 text-red-800 border-red-300', dot: 'bg-red-600' },
};

export const CALENDAR_LABELS = {
  ALWAYS_365: '365 Days (All)',
  DAILY_NO_HOLIDAYS: 'Daily (No Hol.)',
  MON_TO_SAT_NO_HOLIDAYS: 'Mon–Sat (No Hol.)',
  MON_TO_FRI_NO_HOLIDAYS: 'Mon–Fri (No Hol.)',
};

export const DAYS_OF_WEEK = [
  'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY',
];

export const SHIFT_TYPES = ['MORNING', 'DAY', 'EVENING', 'ROTATIONAL'];

export const LEAVE_TYPES = ['PLANNED_LEAVE', 'COMP_OFF', 'SICK_LEAVE', 'UNAVAILABLE'];

export const MONTHS = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
];

export function formatShortDay(dateStr) {
  const d = new Date(dateStr + 'T00:00:00');
  return d.toLocaleDateString('en-US', { weekday: 'short' }).slice(0, 2);
}

export function getDayNum(dateStr) {
  return Number(dateStr.split('-')[2]);
}

export function isSunday(dateStr) {
  return new Date(dateStr + 'T00:00:00').getDay() === 0;
}

export function isWeekend(dateStr) {
  const day = new Date(dateStr + 'T00:00:00').getDay();
  return day === 0 || day === 6;
}
