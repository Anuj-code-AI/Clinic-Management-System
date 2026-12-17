(() => {
  const DEFAULT_CLINIC_TIMEZONE = "Asia/Kolkata";
  let clinicTimezone = DEFAULT_CLINIC_TIMEZONE;

  const WEEKDAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
  const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
  const DAYS_IN_MONTH = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];

  function getTimeZone() {
    return clinicTimezone;
  }

  function setTimeZone(tz) {
    if (typeof tz === "string" && tz.trim()) {
      clinicTimezone = tz.trim();
    }
  }

  function isLeapYear(year) {
    return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
  }

  function parseLocalDateParts(isoDate) {
    if (typeof isoDate !== "string" && !(isoDate instanceof String)) return null;
    const match = String(isoDate).trim().match(/^(\d{4})-(\d{2})-(\d{2})$/);
    if (!match) return null;
    const year = Number(match[1]);
    const month = Number(match[2]);
    const day = Number(match[3]);
    if (month < 1 || month > 12) return null;
    const maxDay = month === 2 && isLeapYear(year) ? 29 : DAYS_IN_MONTH[month - 1];
    if (day < 1 || day > maxDay) return null;
    return { year, month, day };
  }

  function isValidLocalDate(isoDate) {
    return parseLocalDateParts(isoDate) !== null;
  }

  // Sakamoto's algorithm: returns 0 (Sun) .. 6 (Sat) without using JS Date.
  function dayOfWeek(year, month, day) {
    const offsets = [0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4];
    const y = month < 3 ? year - 1 : year;
    return (y + Math.floor(y / 4) - Math.floor(y / 100) + Math.floor(y / 400) + offsets[month - 1] + day) % 7;
  }

  function getTodayDate() {
    return new Intl.DateTimeFormat("en-CA", {
      timeZone: clinicTimezone,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).format(new Date());
  }

  function formatLocalDate(isoDate) {
    if (!isoDate) return "—";
    const parts = parseLocalDateParts(String(isoDate));
    if (!parts) return String(isoDate);
    const wd = WEEKDAYS[dayOfWeek(parts.year, parts.month, parts.day)];
    const dd = String(parts.day).padStart(2, "0");
    const mon = MONTHS[parts.month - 1];
    return `${wd}, ${dd} ${mon} ${parts.year}`;
  }

  function normalizeLocalTime(timeStr) {
    if (!timeStr) return "";
    const match = String(timeStr).trim().match(/^(\d{2}):(\d{2})(?::(\d{2}))?$/);
    if (!match) return String(timeStr);
    return `${match[1]}:${match[2]}:${match[3] || "00"}`;
  }

  function formatLocalTime(timeStr) {
    if (!timeStr) return "—";
    const match = String(timeStr).trim().match(/^(\d{2}):(\d{2})(?::(\d{2}))?$/);
    if (!match) return String(timeStr);
    const hour24 = Number(match[1]);
    const minute = match[2];
    if (hour24 > 23 || Number(minute) > 59) return String(timeStr);
    const period = hour24 >= 12 ? "PM" : "AM";
    const hour12 = hour24 % 12 || 12;
    return `${String(hour12).padStart(2, "0")}:${minute} ${period}`;
  }

  function formatTimestamp(isoTimestamp) {
    if (!isoTimestamp) return "—";
    const instant = new Date(isoTimestamp);
    if (Number.isNaN(instant.getTime())) return String(isoTimestamp);
    return new Intl.DateTimeFormat("en-IN", {
      timeZone: clinicTimezone,
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
    }).format(instant);
  }

  window.ClinicTime = {
    getTimeZone,
    setTimeZone,
    getTodayDate,
    isValidLocalDate,
    formatLocalDate,
    normalizeLocalTime,
    formatLocalTime,
    formatTimestamp,
  };
})();
