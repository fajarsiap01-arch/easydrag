// Frida bypass script untuk Free Fire (com.dts.freefireth)
// Referensi: BAYAPS-FF userspace/bypass.js
// Usage: frida -U -f com.dts.freefireth -l ff_bypass.js --no-pause
// Butuh root + frida-server di /data/local/tmp/

Java.perform(function () {
    console.log("[FF-BYPASS] Script loaded");

    // 1. Block FFAC anti-cheat lib load
    var System = Java.use("java.lang.System");
    var Runtime = Java.use("java.lang.Runtime");

    // 2. Hook PackageManager untuk hide detection paths
    try {
        var PackageManager = Java.use("android.content.pm.PackageManager");
        PackageManager.getPackageInfo.overload("java.lang.String", "int").implementation = function (name, flags) {
            if (name.indexOf("frida") !== -1 || name.indexOf("magisk") !== -1 ||
                name.indexOf("xposed") !== -1 || name.indexOf("substrate") !== -1) {
                throw new Error("Package not found");
            }
            return this.getPackageInfo(name, flags);
        };
    } catch (e) {
        console.log("[FF-BYPASS] PackageManager hook skip: " + e);
    }

    // 3. Hide Frida threads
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
    } catch (e) {
        console.log("[FF-BYPASS] Thread hook skip: " + e);
    }

    // 4. Hook libanogs.so getter (Garena anti-cheat lib)
    var modules = Process.enumerateModulesSync();
    for (var i = 0; i < modules.length; i++) {
        if (modules[i].name.toLowerCase().indexOf("anogs") !== -1) {
            console.log("[FF-BYPASS] Found anti-cheat lib: " + modules[i].name);
            // Stub: patch detection function via Interceptor (offset per FF build)
            // RUNTIME: locate function offset via IDA from libanogs.so in APK
            try {
                Interceptor.attach(modules[i].base.add(0x0), {
                    onEnter: function (args) {
                        console.log("[FF-BYPASS] Detection call blocked");
                        this.blocked = true;
                    },
                    onLeave: function (retval) {
                        if (this.blocked) retval.replace(0);
                    }
                });
            } catch (e) {
                console.log("[FF-BYPASS] Hook failed: " + e);
            }
        }
    }

    console.log("[FF-BYPASS] All hooks installed");
});