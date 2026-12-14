#!/usr/bin/env bash
# Tests de bout en bout de l'API (à travers nginx) avec les comptes de démonstration.
# Usage : bash scripts/smoke-test.sh http://localhost:4200
set -u
BASE=${1:-http://localhost:4200}
PASS="Cairn2026!"
FAILS=0
TMP=$(mktemp -d)

check() { # description, code attendu, code obtenu
  if [ "$2" == "$3" ]; then echo "OK    $1 ($3)"; else echo "ÉCHEC $1 : attendu $2, obtenu $3"; FAILS=$((FAILS+1)); fi
}
call() { # jar, méthode, chemin, corps -> code HTTP (corps dans $TMP/body)
  curl -s -o "$TMP/body" -w "%{http_code}" -b "$TMP/$1" -c "$TMP/$1" -X "$2" -H "Content-Type: application/json" \
    ${4:+-d "$4"} "$BASE$3"
}
login() { call "$1" POST /api/auth/login "{\"email\":\"$2\",\"password\":\"$PASS\"}"; }

check "liste publique des randonnées" 200 "$(call anon GET /api/hikes)"
HIKE=$(python3 -c "import json;d=json.load(open('$TMP/body'));print(d[0]['hikeId'] if d else '')")
echo "      randonnées ouvertes : $(python3 -c "import json;print(len(json.load(open('$TMP/body'))))")"
check "profil sans connexion refusé" 401 "$(call anon GET /api/me/profile)"
check "administration sans connexion refusée" 401 "$(call anon GET /api/admin/clock)"
check "mauvais mot de passe" 401 "$(call bad POST /api/auth/login '{"email":"ana@cairn.ca","password":"faux"}')"

check "connexion randonneuse" 200 "$(login ana ana@cairn.ca)"
check "profil" 200 "$(call ana GET /api/me/profile)"
check "randonnées pour mon niveau" 200 "$(call ana GET /api/hikes/matching)"
check "mes inscriptions" 200 "$(call ana GET /api/me/signups)"
check "randonneuse refusée en administration" 403 "$(call ana GET /api/admin/clock)"
check "randonneuse ne peut pas créer" 403 "$(call ana GET /api/trails)"

check "connexion organisateur" 200 "$(login max max@cairn.ca)"
check "sentiers de la CCN" 200 "$(call max GET /api/trails)"
TRAIL=$(python3 -c "import json;d=json.load(open('$TMP/body'));print(next((t['trailId'] for t in d if t['season']=='TOUTE_L_ANNEE' and t['difficulty'] in ('FACILE','MODERE')), d[0]['trailId'] if d else ''))")
START=$(python3 -c "import datetime as d;print((d.datetime.now()+d.timedelta(days=8)).strftime('%Y-%m-%dT09:00:00'))")
DEADLINE=$(python3 -c "import datetime as d;print((d.datetime.now()+d.timedelta(days=6)).strftime('%Y-%m-%dT18:00:00'))")
check "création d'une randonnée" 201 "$(call max POST /api/hikes "{\"trailId\":\"$TRAIL\",\"title\":\"Test CI\",\"description\":\"\",\"startDateTime\":\"$START\",\"durationMinutes\":180,\"registrationDeadline\":\"$DEADLINE\",\"capacity\":1}")"
NEW=$(python3 -c "import json;print(json.load(open('$TMP/body'))['hikeId'])" 2>/dev/null)
check "inscription (dernière place)" 201 "$(call ana POST /api/hikes/$NEW/signups)"
check "double inscription refusée" 400 "$(call ana POST /api/hikes/$NEW/signups)"
check "détail : randonnée complète" 200 "$(call anon GET /api/hikes/$NEW)"
grep -q '"COMPLETE"' "$TMP/body" && echo "OK    statut COMPLETE" || { echo "ÉCHEC statut COMPLETE"; FAILS=$((FAILS+1)); }
check "annulation sans motif refusée" 400 "$(call max POST /api/hikes/$NEW/cancel '{"reason":""}')"
check "annulation par l'organisateur" 200 "$(call max POST /api/hikes/$NEW/cancel '{"reason":"Alerte d orage"}')"

check "connexion administrateur" 200 "$(login admin admin@cairn.ca)"
check "profil d'un randonneur" 200 "$(call admin GET '/api/admin/hikers?email=bob@cairn.ca')"
check "suspension de l'adhésion" 200 "$(call admin PUT '/api/admin/hikers/membership?email=bob@cairn.ca' '{"membershipStatus":"SUSPENDUE"}')"
check "rapport" 200 "$(call admin GET "/api/admin/report?trailId=$TRAIL&from=2026-01-01&to=2027-12-31")"
check "horloge +30 h" 200 "$(call admin POST /api/admin/clock/advance '{"hours":30}')"
check "minuterie" 200 "$(call admin POST /api/admin/timer/run)"
cat "$TMP/body"; echo
check "déconnexion" 200 "$(call admin POST /api/auth/logout)"
check "session fermée" 401 "$(call admin GET /api/admin/clock)"

check "enregistrement avec code" 201 "$(call anon POST /api/hikers '{"invitationCode":"CAIRN-0010","email":"leo@cairn.ca","password":"Cairn2026!","firstName":"Léo","lastName":"Roy","phoneNumber":"819-555-0142","address":{"street":"12 rue Laurier","city":"Gatineau","postalCode":"J8X 3V8"},"dateOfBirth":"2000-01-01","emergencyContact":{"name":"Marie Roy","phoneNumber":"819-555-0143"},"skillLevel":"DEBUTANT","waiverAccepted":true}')"
check "code déjà utilisé refusé" 400 "$(call anon POST /api/hikers '{"invitationCode":"CAIRN-0010","email":"zoe@cairn.ca","password":"Cairn2026!","firstName":"Zoé","lastName":"Roy","phoneNumber":"819","address":{"street":"1","city":"G","postalCode":"J8X"},"dateOfBirth":"2000-01-01","emergencyContact":{"name":"M","phoneNumber":"8"},"skillLevel":"DEBUTANT","waiverAccepted":true}')"

echo "Courriels reçus par Mailpit :"
curl -s http://localhost:8025/api/v1/messages | python3 -c "import json,sys;d=json.load(sys.stdin);print(d.get('total'));[print('  -',m['To'][0]['Address'],':',m['Subject']) for m in d.get('messages',[])[:15]]" || true

echo "Échecs : $FAILS"
exit $FAILS
