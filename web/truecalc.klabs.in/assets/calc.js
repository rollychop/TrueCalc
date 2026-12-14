/* TrueCalc web calculators. Math mirrors EmiCalc.kt, GstCalc.kt, InterestCalc.kt. No dependencies. */
(function (root) {
  "use strict";
  var TC = {};

  // EmiCalc.calculate (no extra charges on the web version)
  TC.emi = function (principal, annualRatePct, termMonths) {
    var r = annualRatePct / 12 / 100;
    if (r === 0) return { emi: principal / termMonths, total: principal, interest: 0 };
    var g = Math.pow(1 + r, termMonths);
    var emi = (principal * r * g) / (g - 1);
    var total = emi * termMonths;
    return { emi: emi, total: total, interest: total - principal };
  };

  // EmiCalc.yearlySchedule
  TC.emiYearly = function (principal, annualRatePct, termMonths) {
    var r = annualRatePct / 12 / 100, e = TC.emi(principal, annualRatePct, termMonths).emi;
    var bal = principal, rows = [], pp = 0, ip = 0;
    for (var m = 1; m <= termMonths; m++) {
      var i = bal * r, p = e - i; bal -= p; pp += p; ip += i;
      if (m % 12 === 0 || m === termMonths) {
        rows.push({ year: Math.ceil(m / 12), principal: pp, interest: ip, balance: m === termMonths ? 0 : Math.max(bal, 0) });
        pp = 0; ip = 0;
      }
    }
    return rows;
  };

  // GstCalc.calculate. mode: "add" | "remove". Null on invalid input.
  TC.gst = function (amount, rate, mode) {
    if (!(amount >= 0) || !(rate >= 0 && rate <= 100)) return null;
    var net, gst;
    if (mode === "remove") { net = amount * 100 / (100 + rate); gst = amount - net; }
    else { net = amount; gst = amount * rate / 100; }
    return { net: net, gst: gst, gross: net + gst, cgst: gst / 2, sgst: gst / 2, rate: rate };
  };

  // InterestCalc.fixedDeposit: A = P (1 + r/n)^(n t)
  TC.fd = function (principal, annualRatePct, years, n) {
    var a = principal * Math.pow(1 + annualRatePct / 100 / n, n * years);
    return { amount: a, interest: a - principal, principal: principal };
  };

  // SipCalc.sip: instalment at the start of each month, compounded monthly at annual ÷ 12,
  // raised by stepUpPct every 12 months. Null on invalid input.
  TC.sip = function (monthly, annualReturnPct, years, stepUpPct) {
    stepUpPct = stepUpPct || 0;
    if (!(monthly > 0) || !(annualReturnPct >= 0) || !(stepUpPct >= 0)) return null;
    if (!(years >= 1 && years <= 99) || Math.floor(years) !== years) return null;
    var i = annualReturnPct / 12 / 100, bal = 0, inv = 0, rows = [];
    for (var y = 1; y <= years; y++) {
      var inst = monthly * Math.pow(1 + stepUpPct / 100, y - 1);
      for (var m = 0; m < 12; m++) { bal = (bal + inst) * (1 + i); inv += inst; }
      rows.push({ year: y, installment: inst, invested: inv, value: bal });
    }
    return { value: bal, invested: inv, gains: bal - inv, yearly: rows };
  };

  // RecurringDepositCalc.calculate, monthly instalments. N = whole instalments paid; instalment k
  // (paid at k/12 years) compounds until maturity at t years, so a tenure ending part-way through a
  // month earns nothing on money not yet deposited:
  // M = I × (1 + r/n)^(n t) × (1 − q^N) / (1 − q), q = (1 + r/n)^(−n/12)
  TC.rd = function (installment, annualRatePct, years, n) {
    var r = annualRatePct / 100 / n, o = 1 + r;
    var count = Math.floor(years * 12 + 1e-9);
    var invested = installment * count;
    var amount;
    if (r === 0) {
      amount = invested;
    } else {
      var q = Math.pow(o, -n / 12);
      amount = installment * Math.pow(o, n * years) * (1 - Math.pow(q, count)) / (1 - q);
    }
    return { amount: amount, invested: invested, interest: amount - invested };
  };

  // PPF: yearly deposit made at the start of each financial year, compounded yearly.
  TC.ppf = function (yearly, annualRatePct, years) {
    var bal = 0, inv = 0, i = annualRatePct / 100;
    for (var y = 1; y <= years; y++) { bal = (bal + yearly) * (1 + i); inv += yearly; }
    return { amount: bal, invested: inv, interest: bal - inv };
  };

  // AgeCalc.calculate. Dates are {y, m (1-12), d}. A 29 Feb birthday falls on 1 Mar in
  // non-leap years. Null when dob is after asOf.
  function isLeap(y) { return (y % 4 === 0 && y % 100 !== 0) || y % 400 === 0; }
  function dim(y, m) { return new Date(Date.UTC(y, m, 0)).getUTCDate(); }
  function cmp(a, b) { return (a.y - b.y) || (a.m - b.m) || (a.d - b.d); }
  function dayNo(a) { return Math.round(Date.UTC(a.y, a.m - 1, a.d) / 86400000); }
  function birthdayIn(dob, y) {
    if (dob.m === 2 && dob.d === 29 && !isLeap(y)) return { y: y, m: 3, d: 1 };
    return { y: y, m: dob.m, d: dob.d };
  }
  function plusMonths(a, n) {
    var t = a.y * 12 + (a.m - 1) + n, y = Math.floor(t / 12), m = t - y * 12 + 1;
    return { y: y, m: m, d: Math.min(a.d, dim(y, m)) };
  }
  // java.time.Period.between, months and days part (start <= end)
  function period(s, e) {
    var months = (e.y * 12 + e.m) - (s.y * 12 + s.m), days = e.d - s.d;
    if (months > 0 && days < 0) { months--; days = dayNo(e) - dayNo(plusMonths(s, months)); }
    return { years: Math.floor(months / 12), months: months % 12, days: days };
  }
  TC.age = function (dob, asOf) {
    if (cmp(dob, asOf) > 0) return null;
    var years = asOf.y - dob.y;
    if (cmp(birthdayIn(dob, asOf.y), asOf) > 0) years--;
    var last = years === 0 ? dob : birthdayIn(dob, dob.y + years), p = period(last, asOf);
    var totalDays = dayNo(asOf) - dayNo(dob);
    var thisYears = birthdayIn(dob, asOf.y);
    var next = cmp(thisYears, asOf) < 0 ? birthdayIn(dob, asOf.y + 1) : thisYears;
    if (cmp(next, dob) === 0) next = birthdayIn(dob, dob.y + 1);
    return {
      years: years, months: p.months, days: p.days,
      totalMonths: years * 12 + p.months, totalDays: totalDays,
      totalWeeks: Math.floor(totalDays / 7), remainderDays: totalDays % 7,
      bornOn: new Date(Date.UTC(dob.y, dob.m - 1, dob.d)).getUTCDay(),
      nextBirthday: next, daysToNextBirthday: dayNo(next) - dayNo(asOf),
      isBirthdayToday: cmp(next, asOf) === 0, nextAge: next.y - dob.y
    };
  };

  TC.inr = function (x, d) {
    if (!isFinite(x)) return "-";
    d = d || 0;
    return "₹" + x.toLocaleString("en-IN", { minimumFractionDigits: d, maximumFractionDigits: d });
  };

  // Browser helpers
  TC.val = function (id) {
    var s = document.getElementById(id).value.trim();
    return s === "" ? NaN : Number(s);
  };
  TC.set = function (id, text) { document.getElementById(id).textContent = text; };
  TC.seg = function (groupId, onChange) {
    var g = document.getElementById(groupId), btns = g.querySelectorAll("button");
    g.addEventListener("click", function (e) {
      var b = e.target.closest("button"); if (!b) return;
      for (var i = 0; i < btns.length; i++) btns[i].setAttribute("aria-pressed", btns[i] === b ? "true" : "false");
      onChange();
    });
    return function () {
      for (var i = 0; i < btns.length; i++) if (btns[i].getAttribute("aria-pressed") === "true") return btns[i].dataset.v;
    };
  };
  TC.watch = function (ids, fn) {
    ids.forEach(function (id) { document.getElementById(id).addEventListener("input", fn); });
  };

  if (typeof module !== "undefined" && module.exports) module.exports = TC; else root.TC = TC;
})(this);
