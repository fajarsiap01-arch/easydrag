// Frida bypass script untuk Free Fire (com.dts.freefireth)
Java.perform(function () {
    console.log("[RCX-BYPASS] Script loaded");

    try {
        var PackageManager = Java.use("android.content.pm.PackageManager");
        PackageManager.getPackageInfo.overload("java.lang.String", "int").implementation = function (name, flags) {
            if (name.indexOf("frida") !== -1 || name.indexOf("magisk") !== -1 ||
                name.indexOf("xposed") !== -1 || name.indexOf("substrate") !== -1) {
                throw new Error("Package not found");
            }
            return this.getPackageInfo(name, flags);
        };
    } catch (e) { console.log("[RCX-BYPASS] PM hook skip: " + e); }

    try {
        var Thread = Java.use("java.lang.Thread");
        Thread.getName.overload().implementation = function () {
            var n = this.getName();
            if (n && (n.indexOf("gum-js-loop") !== -1 || n.indexOf("gmain") !== -1 ||
                      n.indexOf("pool-frida") !== -1)) {
                return "Thread-" + Math.floor(Math.random() * 9999);
            }
            return n;
        };
    } catch (e) { console.log("[RCX-BYPASS] Thread hook skip: " + e); }

    var modules = Process.enumerateModulesSync();
    for (var i = 0; i < modules.length; i++) {
        if (modules[i].name.toLowerCase().indexOf("anogs") !== -1) {
            console.log("[RCX-BYPASS] Found anti-cheat lib: " + modules[i].name);
            // RUNTIME: locate function offset via IDA from libanogs.so in APK
        }
    }
    console.log("[RCX-BYPASS] All hooks installed");
});