// Checks the Play listing drafts against Google Play's length limits.
// Usage: node docs/play-listing/check.js
const fs = require("fs"), path = require("path");
const LIMITS = { "App name": 30, "Short description": 80, "Full description": 4000 };
let bad = 0;
for (const file of ["en-IN.md", "hi-IN.md"]) {
  const md = fs.readFileSync(path.join(__dirname, file), "utf8").replace(/\r/g, "");
  for (const [section, max] of Object.entries(LIMITS)) {
    const m = md.match(new RegExp("## " + section + "\\n\\n([\\s\\S]*?)\\n\\n## "));
    if (!m) { bad++; console.log(file, section, "MISSING"); continue; }
    const len = [...m[1].trim()].length; // Play counts characters, not bytes
    if (len > max) bad++;
    console.log(`${file.padEnd(8)} ${section.padEnd(18)} ${String(len).padStart(4)} / ${max}${len > max ? "  TOO LONG" : ""}`);
  }
  const wn = md.match(/## What's new[^\n]*\n\n([\s\S]*)$/);
  if (wn) {
    const len = [...wn[1].trim()].length;
    if (len > 500) bad++;
    console.log(`${file.padEnd(8)} ${"What's new".padEnd(18)} ${String(len).padStart(4)} / 500${len > 500 ? "  TOO LONG" : ""}`);
  }
}
process.exitCode = bad ? 1 : 0;
console.log(bad ? bad + " over the limit" : "All within Play limits");
