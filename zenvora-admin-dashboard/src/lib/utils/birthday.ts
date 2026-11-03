/**
 * Birthday utility functions for parsing DD/MM/YYYY and calculating
 * today's birthdays, upcoming birthdays, and age.
 */

export function isBirthdayToday(birthDate?: string): boolean {
  if (!birthDate) return false;
  const parts = birthDate.trim().split(/[-/.]/);
  if (parts.length !== 3) return false;
  const now = new Date();
  const currentDay = now.getDate();
  const currentMonth = now.getMonth() + 1; // 1-12
  if (parts[0].length === 4) {
    // YYYY-MM-DD
    return Number(parts[1]) === currentMonth && Number(parts[2]) === currentDay;
  } else {
    // DD/MM/YYYY or DD-MM-YYYY
    return Number(parts[0]) === currentDay && Number(parts[1]) === currentMonth;
  }
}

export function isUpcomingBirthday(birthDate?: string, withinDays: number = 7): { isUpcoming: boolean; daysLeft: number } {
  if (!birthDate) return { isUpcoming: false, daysLeft: -1 };
  const parts = birthDate.trim().split(/[-/.]/);
  if (parts.length !== 3) return { isUpcoming: false, daysLeft: -1 };
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  let bDay = 0;
  let bMonth = 0;
  if (parts[0].length === 4) {
    bMonth = Number(parts[1]) - 1;
    bDay = Number(parts[2]);
  } else {
    bDay = Number(parts[0]);
    bMonth = Number(parts[1]) - 1;
  }
  let nextBday = new Date(now.getFullYear(), bMonth, bDay);
  if (nextBday < today) {
    nextBday = new Date(now.getFullYear() + 1, bMonth, bDay);
  }
  const diffMs = nextBday.getTime() - today.getTime();
  const diffDays = Math.round(diffMs / (1000 * 60 * 60 * 24));
  return {
    isUpcoming: diffDays > 0 && diffDays <= withinDays,
    daysLeft: diffDays,
  };
}

export function calculateAge(birthDate?: string): number | null {
  if (!birthDate) return null;
  const parts = birthDate.trim().split(/[-/.]/);
  if (parts.length !== 3) return null;
  const now = new Date();
  let year = 0;
  let month = 0;
  let day = 0;
  if (parts[0].length === 4) {
    year = Number(parts[0]);
    month = Number(parts[1]) - 1;
    day = Number(parts[2]);
  } else {
    day = Number(parts[0]);
    month = Number(parts[1]) - 1;
    year = Number(parts[2]);
  }
  if (!year || year < 1900 || year > now.getFullYear()) return null;
  let age = now.getFullYear() - year;
  const m = now.getMonth() - month;
  if (m < 0 || (m === 0 && now.getDate() < day)) {
    age--;
  }
  return age >= 0 ? age : null;
}
