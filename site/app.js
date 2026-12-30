(function () {
  var ua = navigator.userAgent || "";
  var isIPhone = /iPhone|iPod/.test(ua);
  var isAndroid = /Android/i.test(ua);

  var iphoneNote = document.getElementById("iphone-note");
  if (isIPhone && iphoneNote) {
    iphoneNote.hidden = false;
  }

  var params = new URLSearchParams(window.location.search);
  if (!isAndroid || params.get("get") !== "1") {
    return;
  }

  var started = document.getElementById("download-started");
  if (started) {
    started.hidden = false;
  }

  var install = document.getElementById("install");
  if (install) {
    var reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    install.scrollIntoView({
      behavior: reduceMotion ? "auto" : "smooth",
      block: "start"
    });
  }

  var alreadyStarted = false;
  try {
    alreadyStarted = sessionStorage.getItem("logix-apk-get") === "1";
    sessionStorage.setItem("logix-apk-get", "1");
  } catch (err) {
    alreadyStarted = false;
  }

  if (!alreadyStarted) {
    window.location.assign("/logix-transit.apk");
  }
})();
