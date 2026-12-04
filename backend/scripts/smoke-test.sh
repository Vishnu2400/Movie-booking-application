#!/usr/bin/env bash
# Walks through the main flows against a running stack (docker compose up).
# Needs: curl, jq.   Usage: ./scripts/smoke-test.sh [gateway-url]
set -uo pipefail

BASE="${1:-http://localhost:8080}"
MANAGER_USERNAME="${MANAGER_USERNAME:-manager}"
MANAGER_PASSWORD="${MANAGER_PASSWORD:-manager123}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
POSTER="$SCRIPT_DIR/../../images/RRR.jpg"
RUN="$(date +%s)"            # makes usernames unique so the script can be run many times
BODY_FILE="$(mktemp)"
trap 'rm -f "$BODY_FILE"' EXIT
PASS=0
FAIL=0

# call METHOD PATH [TOKEN] [JSON]  -> sets $STATUS and $BODY
call() {
  local method=$1 path=$2 token=${3:-} data=${4:-}
  local args=(-s -o "$BODY_FILE" -w '%{http_code}' -X "$method" "$BASE$path")
  [[ -n $token ]] && args+=(-H "Authorization: Bearer $token")
  [[ -n $data ]] && args+=(-H 'Content-Type: application/json' -d "$data")
  STATUS=$(curl "${args[@]}")
  BODY=$(cat "$BODY_FILE")
}

check() {  # check "description" expected_status
  if [[ $STATUS == "$2" ]]; then
    PASS=$((PASS + 1)); printf '  \033[32mPASS\033[0m %s (%s)\n' "$1" "$STATUS"
  else
    FAIL=$((FAIL + 1)); printf '  \033[31mFAIL\033[0m %s: expected %s, got %s\n       %s\n' "$1" "$2" "$STATUS" "$BODY"
  fi
}

echo "Waiting for all services to answer through $BASE ..."
ready=false
for _ in $(seq 1 90); do
  # A wrong login gives 401 only when user-service is up (the gateway gives 5xx while it's down).
  login=$(curl -s -o /dev/null -w '%{http_code}' -X POST -H 'Content-Type: application/json' \
    -d '{"username":"nobody","password":"nothing"}' "$BASE/api/auth/login")
  if [[ $login == 401 ]] && curl -sf "$BASE/api/movies" >/dev/null && curl -sf "$BASE/api/bookings/prices" >/dev/null; then
    ready=true; break
  fi
  sleep 2
done
$ready || { echo "Services did not come up in time. Check: docker compose logs"; exit 1; }

echo "== Public endpoints"
call GET /api/movies;                 check "list movies without logging in" 200
echo "     $(echo "$BODY" | jq length) movies in the catalogue"
call GET /api/bookings/prices;        check "see ticket prices" 200

echo "== Security"
call POST /api/bookings "" '{"movieId":1,"premiumTickets":1,"normalTickets":0}'
check "booking without login is refused" 401
call GET /api/bookings/me "not.a.real.token"; check "fake token is refused" 401

echo "== Manager"
call POST /api/auth/login "" "{\"username\":\"$MANAGER_USERNAME\",\"password\":\"$MANAGER_PASSWORD\",\"role\":\"MANAGER\"}"
check "manager logs in" 200
MANAGER_TOKEN=$(echo "$BODY" | jq -r .token)
ADMIN="admin_$RUN"
call POST /api/admins "$MANAGER_TOKEN" "{\"username\":\"$ADMIN\",\"email\":\"$ADMIN@example.com\",\"password\":\"adminpass\",\"fullName\":\"Test Admin\"}"
check "manager creates an admin" 201
call GET /api/admins "$MANAGER_TOKEN"; check "manager lists admins" 200

echo "== Admin"
call POST /api/auth/login "" "{\"username\":\"$ADMIN\",\"password\":\"adminpass\",\"role\":\"ADMIN\"}"
check "admin logs in" 200
ADMIN_TOKEN=$(echo "$BODY" | jq -r .token)
call POST /api/movies "$ADMIN_TOKEN" '{"title":"Smoke Test Movie","genre":"Drama","releaseDate":"2024-05-01","durationMinutes":120}'
check "admin adds a movie" 201
NEW_MOVIE_ID=$(echo "$BODY" | jq -r .id)
call PUT "/api/movies/$NEW_MOVIE_ID" "$ADMIN_TOKEN" '{"title":"Smoke Test Movie 2","genre":"Drama","releaseDate":"2024-05-01","durationMinutes":125}'
check "admin updates the movie" 200
if [[ -f $POSTER ]]; then
  STATUS=$(curl -s -o "$BODY_FILE" -w '%{http_code}' -X PUT -H "Authorization: Bearer $ADMIN_TOKEN" \
    -F "file=@$POSTER" "$BASE/api/movies/$NEW_MOVIE_ID/poster"); BODY=$(cat "$BODY_FILE")
  check "admin uploads a poster" 200
  STATUS=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/movies/$NEW_MOVIE_ID/poster"); BODY=""
  check "anyone can download the poster" 200
fi

echo "== Customer"
CUSTOMER="user_$RUN"
call POST /api/auth/register "" "{\"username\":\"$CUSTOMER\",\"email\":\"$CUSTOMER@example.com\",\"password\":\"secret123\",\"fullName\":\"Test Customer\"}"
check "customer signs up" 201
call POST /api/auth/login "" "{\"username\":\"$CUSTOMER\",\"password\":\"secret123\"}"
check "customer logs in" 200
USER_TOKEN=$(echo "$BODY" | jq -r .token)
call POST /api/movies "$USER_TOKEN" '{"title":"Hack","genre":"x","releaseDate":"2024-01-01","durationMinutes":1}'
check "customer cannot add movies" 403
call POST /api/bookings "$USER_TOKEN" "{\"movieId\":$NEW_MOVIE_ID,\"premiumTickets\":2,\"normalTickets\":3}"
check "customer books 2 premium + 3 normal" 201
echo "     total charged: \$$(echo "$BODY" | jq -r .total) (95.00 with default prices)"
call POST /api/bookings "$USER_TOKEN" "{\"movieId\":$NEW_MOVIE_ID,\"premiumTickets\":0,\"normalTickets\":0}"
check "booking zero tickets is refused" 400
call POST /api/bookings "$USER_TOKEN" '{"movieId":999999,"premiumTickets":1,"normalTickets":0}'
check "booking a movie that doesn't exist is refused" 404
call GET /api/bookings/me/latest "$USER_TOKEN"; check "customer sees latest receipt" 200
call GET /api/bookings "$USER_TOKEN";           check "customer cannot see everyone's bookings" 403

echo "== Staff reports"
call GET /api/bookings "$ADMIN_TOKEN";            check "admin sees all bookings" 200
call GET /api/bookings/summary "$MANAGER_TOKEN";  check "manager sees dashboard summary" 200
echo "     $BODY"

echo "== Clean up"
call DELETE "/api/movies/$NEW_MOVIE_ID" "$ADMIN_TOKEN"; check "admin deletes the test movie" 204
call DELETE "/api/admins/$ADMIN" "$MANAGER_TOKEN";      check "manager deletes the test admin" 204

echo
echo "Passed: $PASS   Failed: $FAIL"
[[ $FAIL -eq 0 ]]
