[ "$ARCH" = arm64 ] || abort "ARM64 required"
[ "$API" = 37 ] || abort "Lab build restricted to SDK 37"
[ "$KSU" = true ] || abort "KernelSU installer required"
touch "$MODPATH/disable" || abort "Cannot start disabled"
set_perm "$MODPATH/action.sh" 0 0 0755
set_perm "$MODPATH/zygisk/arm64-v8a.so" 0 0 0644
ui_print "Inactive. No routing. Manual activation only after approval."
