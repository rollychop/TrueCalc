# truecalc.klabs.in

Static site for shared links and Android App Links, served by nginx on `oci-server`
(behind Cloudflare, Let's Encrypt cert via certbot).

- Web root: `/var/www/truecalc.klabs.in` (fonts are copied from `app/src/main/res/font`)
- nginx site: `/etc/nginx/sites-available/truecalc.klabs.in` (copy in `nginx-truecalc.klabs.in.conf`)
- `/.well-known/assetlinks.json`: app signing fingerprints. Play App Signing, Play upload and debug SHA-256s are listed for `com.brohit.truecalc`;
  copy new ones from Play Console → App integrity → App signing if a key changes.
- `/t/<tool_id>?<inputs>`: landing page for shared links when the app isn't installed.

Deploy: `scp -r web/truecalc.klabs.in/* web/truecalc.klabs.in/.well-known oci-server:/tmp/tc/ && ssh oci-server 'sudo cp -r /tmp/tc/. /var/www/truecalc.klabs.in/'`
