// Koppelt de kopieer- en CSV-knop van de site aan Android: een WebView heeft zelf geen klembord of downloads.
(function () {
  if (window.__lab160bpm) return;
  window.__lab160bpm = true;
  var app = window.LAB160BPM, blobs = {}, make = URL.createObjectURL;
  Object.defineProperty(navigator, "clipboard", {
    configurable: true,
    value: {
      writeText: function (t) {
        return app.copy(String(t)) ? Promise.resolve() : Promise.reject(new Error("klembord"));
      },
    },
  });
  URL.createObjectURL = function (b) {
    var u = make.call(URL, b);
    blobs = {};
    blobs[u] = b;
    return u;
  };
  document.addEventListener("click", function (e) {
    var a = e.target.closest && e.target.closest("a[download]"), b = a && blobs[a.href];
    if (!b) return;
    e.preventDefault();
    var r = new FileReader();
    r.onload = function () { app.save(a.download, String(r.result).split(",")[1] || ""); };
    r.readAsDataURL(b);
  }, true);
})();
