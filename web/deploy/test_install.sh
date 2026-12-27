#!/bin/bash
# Runs the install script against a throwaway server folder, with curl replaced.
# It changes /var/www and adds users, so run it only in a container:
#   python3 web/deploy/extract_install.py web/deploy/aws.yaml web/deploy/install.sh
#   docker run --rm --network none -v "$PWD/web/deploy:/t:ro" ubuntu:24.04 bash /t/test_install.sh
set -uo pipefail
[ -f /.dockerenv ] || { echo "Run this in a container." >&2; exit 2; }
useradd ec2-user 2>/dev/null; groupadd nginx 2>/dev/null
R=/var/www/ulpan.games-releases; L=/var/www/ulpan.games; mkdir -p $R /assets /stub
cat > /stub/curl <<'C'
#!/bin/bash
out=; for a; do u=$a; done
while [ $# -gt 0 ]; do [ "$1" = -o ] && out=$2; shift; done
case "$u" in
 https://github.com/doradsoft/Ulpan/releases/download/*) f=/assets/$(basename "$(dirname "$u")").tgz; [ -f "$f" ] && cp "$f" "$out" || exit 22;;
 https://ulpan.games/*) [ -e /broken ] && exit 22; p=/var/www/ulpan.games/${u#https://ulpan.games/}; [ -d "$p" ] && p=$p/index.html; cat "$p" 2>/dev/null || exit 22;;
 *) exit 99;; esac
C
chmod +x /stub/curl; export PATH=/stub:$PATH
site(){ d=$1; mkdir -p $d/privacy $d/_next/static; echo home>$d/index.html; echo p>$d/privacy/index.html; echo sw>$d/sw.js; echo "$2">$d/_next/static/$2.js; }
pack(){ t=$(mktemp -d); site $t $1; echo $1>$t/release.txt; [ "${2:-}" = link ] && ln -s /etc/passwd $t/evil; (cd $t; find . -type f ! -name SHA256SUMS -print0 | xargs -0 sha256sum > /tmp/s; mv /tmp/s SHA256SUMS); [ "${2:-}" = tamper ] && echo x>>$t/index.html; tar -czf /assets/$1.tgz -C $t .; }
run(){ s=${2:-$(sha256sum /assets/$1.tgz | cut -d' ' -f1)}; sed "s/{{ Release }}/$1/; s/{{ Sha256 }}/$s/" /t/install.sh > /tmp/i.sh; bash /tmp/i.sh > /tmp/log 2>&1; rc=$?; }
live(){ basename $(readlink $L); }
n=0; bad=0; ok(){ n=$((n+1)); if eval "$2"; then echo "ok   $1"; else bad=$((bad+1)); echo "FAIL $1 (rc=$rc live=$(live))"; cat /tmp/log; fi; }
site $R/site-140-x manual; site $R/site-143-y other; ln -s $R/site-140-x $L
pack web-10.1; run web-10.1; ok "installs over a hand-made release" '[ $rc = 0 ] && [ $(live) = web-10.1 ]'
ok "keeps the previous release scripts" '[ -f $L/_next/static/manual.js ]'
ok "gives the files to ec2-user and nginx" '[ "$(stat -c %U:%G:%a $L/index.html)" = ec2-user:nginx:644 ]'
run web-10.1; ok "same release again changes nothing" '[ $rc = 0 ] && grep -q already /tmp/log'
pack web-9.3; run web-9.3; ok "refuses an earlier run" '[ $rc != 0 ] && [ $(live) = web-10.1 ]'
pack web-11.1; run web-11.1 $(printf 0%.0s {1..64}); ok "refuses a wrong checksum" '[ $rc != 0 ] && [ $(live) = web-10.1 ]'
pack web-11.1 link; run web-11.1; ok "refuses links in the archive" '[ $rc != 0 ] && [ $(live) = web-10.1 ]'
pack web-11.1 tamper; run web-11.1; ok "refuses a file that differs from the list" '[ $rc != 0 ] && [ $(live) = web-10.1 ]'
run web-12.1 $(printf 0%.0s {1..64}); ok "fails when the download is missing" '[ $rc != 0 ] && [ $(live) = web-10.1 ]'
pack web-11.1; touch /broken; run web-11.1; ok "goes back when the site does not answer" '[ $rc != 0 ] && [ $(live) = web-10.1 ]'; rm /broken
run web-11.1; ok "the same release can be retried" '[ $rc = 0 ] && [ $(live) = web-11.1 ]'
ok "drops scripts older than the previous release" '[ -f $L/_next/static/web-10.1.js ] && [ ! -e $L/_next/static/manual.js ]'
for v in 11.2 12.1 13.1; do pack web-$v; run web-$v; done
ok "keeps the three newest" '[ "$(ls -d $R/web-* | xargs -n1 basename | sort -V | tr "\n" " ")" = "web-11.2 web-12.1 web-13.1 " ]'
ok "leaves hand-made releases alone" '[ -d $R/site-140-x ] && [ -d $R/site-143-y ]'
ok "leaves no temporary files" '[ -z "$(ls -A $R | grep "^\.")" ] && [ ! -e $L.next ] && [ ! -L $L.next ]'
ln -sfn /etc $L; pack web-14.1; run web-14.1; ok "refuses an unexpected live folder" '[ $rc != 0 ] && [ "$(readlink $L)" = /etc ]'
echo "$((n-bad)) of $n passed"; exit $bad
