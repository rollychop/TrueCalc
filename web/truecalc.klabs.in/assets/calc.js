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
