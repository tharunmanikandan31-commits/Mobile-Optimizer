package com.perfcheck.pro

/** Whitelist of shell actions that the web UI may trigger. Nothing else is ever executed. */
object Commands {
    val map: Map<String, String> = mapOf(
        "scan" to (
            "echo '== identity'; id; echo; " +
            "echo '== battery'; dumpsys battery | head -n 14; echo; " +
            "echo '== memory (top processes)'; dumpsys meminfo | head -n 30; echo; " +
            "echo '== storage'; df -h /data | tail -n 2; echo; " +
            "echo '== thermal'; dumpsys thermalservice 2>/dev/null | grep -iE 'status|temp' | head -n 8; echo; " +
            "echo '== apps'; echo \"user apps: \$(pm list packages -3 | wc -l)   system apps: \$(pm list packages -s | wc -l)\""
        ),
        "cache" to "pm trim-caches 999G; echo 'App caches trimmed'",
        "kill" to "am kill-all; echo 'Background processes stopped'",
        "dexopt" to "cmd package bg-dexopt-job; echo 'Background dexopt job finished'",
        "compile" to "cmd package compile -m speed-profile -a; echo 'Compilation finished'",
        "trim" to "sm idle-maint run; echo 'Idle maintenance started'",
        "animfast" to "settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5; echo 'Animations set to 0.5x'",
        "animreset" to "settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0; echo 'Animations reset to 1x'"
    )
}
