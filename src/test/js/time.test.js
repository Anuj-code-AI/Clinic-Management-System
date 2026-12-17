// Intentionally not executed in this session.
// Run with Node.js (e.g., `node src/test/js/time.test.js`).
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const timeScriptPath = path.resolve(
  __dirname,
  "../../main/resources/static/js/core/time.js"
);
const code = fs.readFileSync(timeScriptPath, "utf8");

const sandbox = { window: {}, Intl, Date };
vm.runInNewContext(code, sandbox);

const ClinicTime = sandbox.window.ClinicTime;

// 1. Default timezone is Asia/Kolkata
assert.equal(ClinicTime.getTimeZone(), "Asia/Kolkata");

// 2. Local date validation & formatting without JS Date shifting
assert.equal(ClinicTime.isValidLocalDate("2026-12-17"), true);
assert.equal(ClinicTime.isValidLocalDate("2026-02-29"), false);
assert.equal(ClinicTime.isValidLocalDate("2024-02-29"), true);
assert.equal(ClinicTime.formatLocalDate("2026-12-17"), "Thu, 17 Dec 2026");

// 3. Local time normalization & formatting preserve wall-clock time
assert.equal(ClinicTime.normalizeLocalTime("14:20"), "14:20:00");
assert.equal(ClinicTime.normalizeLocalTime("14:20:00"), "14:20:00");
assert.equal(ClinicTime.formatLocalTime("14:20:00"), "02:20 PM");
assert.equal(ClinicTime.formatLocalTime("00:15:00"), "12:15 AM");

// 4. Absolute UTC timestamp formats in clinic timezone (IST = UTC+05:30)
const formatted = ClinicTime.formatTimestamp("2026-12-17T08:50:00Z");
assert.ok(formatted.includes("17 Dec 2026"));
assert.ok(formatted.toLowerCase().includes("02:20 pm"));
