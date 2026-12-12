#!/system/bin/sh
# Manual manager action only. No boot script. Only local session files are touched.
set -eu
cd /data/adb/modules/adaway_lab_presence || exit 1
umask 077
fail() { echo "OFF - $1"; exit 1; }
previous=off
if [ -f session ] && [ ! -L session ]; then
    read -r previous old_a old_b old_time < session || previous=off
fi
rm -f session session.tmp
[ ! -e disable ] && [ ! -e remove ] || fail "module disabled"
case "$previous" in
    C) mode=S ;;
    S) echo "OFF"; exit 0 ;;
    *) mode=C ;;
esac
# Reject split APKs, unfamiliar versions, shared UIDs and secondary profiles.
packages=$(pm list packages -U --user 0) || fail "package manager unavailable"
witness() {
    pkg=$1
    path=$(pm path --user 0 "$pkg") || return 1
    case "$path" in package:/data/app/*/base.apk) ;; *) return 1 ;; esac
    path=${path#package:}
    [ -f "$path" ] && [ ! -L "$path" ] || return 1
    sum=$(sha256sum "$path") || return 1
    [ "${sum%% *}" = "$2" ] || return 1
    uid=$(printf '%s\n' "$packages" | awk -v p="package:$pkg" '$1==p && NF==2 {sub(/^uid:/,"",$2);print $2}')
    case "$uid" in 1[0-9][0-9][0-9][0-9]) ;; *) return 1 ;; esac
    count=$(printf '%s\n' "$packages" | awk -v u="uid:$uid" '$2==u {n++} END {print n+0}')
    [ "$count" = 1 ] || return 1
    echo "$uid"
}
a=$(witness fr.chuppito.lab.first a3f6099b6d262ab640d37fb62406db9a04c63fd23e31b4cfac68bc9739dc2255) || fail "first APK or UID"
b=$(witness fr.chuppito.lab.second 588306e9f1654c10491585ac5dbce63b8735651689aab7b9f8af1ebceb97e89d) || fail "second APK or UID"
[ "$a" != "$b" ] || fail "shared UID"
stamp=$(date +%s)
printf '%s %s %s %s\n' "$mode" "$a" "$b" "$stamp" > session.tmp
chmod 0644 session.tmp
mv session.tmp session
echo "Mode $mode / A=$a / B=$b / session=$stamp / 600 s. No DNS change."
