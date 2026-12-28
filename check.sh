#!/usr/bin/env bash
# One command to check the work: ./check.sh        (everything)
#                                ./check.sh fast   (no Gradle)
set -uo pipefail
cd "$(dirname "$0")"
bad=0
say() { printf '%s  %s\n' "$1" "$2"; [ "$1" = OK ] || bad=1; }
none() { # title, pattern, folder: OK when nothing is found
  local found
  found=$(grep -rnE --include='*.kt' "$2" "$3" 2>/dev/null | head -5)
  if [ -z "$found" ]; then say OK "$1"; else say BAD "$1"; printf '%s\n' "$found"; fi
}

key=app/src/test/resources/answer-key.json
want=ea5a189a4b2451aa2b9240ca9e3ff8ad3546682a5dd6968c14423d01cf2a45f3
if [ "$(sha256sum "$key" | cut -d' ' -f1)" = "$want" ]; then say OK "the answer key was not changed"
else say BAD "the answer key was CHANGED"; fi

none "no test is switched off" '@(Ignore|Disabled)|assumeTrue|assumeFalse' app/src
none "no '!!' in the app" '!!' app/src/main
none "nothing left for later" 'TODO|FIXME|NotImplemented' app/src/main
long=$(find app/src -name '*.kt' -exec wc -l {} + 2>/dev/null | awk '$2 != "total" && $1 > 300')
if [ -z "$long" ]; then say OK "no file over 300 lines"; else say BAD "too long:"; echo "$long"; fi
if [ -z "$(git status --porcelain)" ]; then say OK "all is committed"; else echo "NOTE  not committed yet:"; git status --short; fi

if [ "${1:-}" != fast ]; then
  if [ ! -x gradlew ]; then say BAD "no project yet (Task 1)"
  else
    log=$(mktemp)
    if ./gradlew ktlintCheck testGithubDebugUnitTest lintGithubDebug assembleGithubDebug >"$log" 2>&1
    then say OK "format, tests, lint and build"
    else say BAD "format, tests, lint or build: $log"; grep -E 'FAILED|error:|e: |What went wrong' -A2 "$log" | head -20; fi
    count=$(grep -rhoE '<testsuite [^>]*tests="[0-9]+"' app/build/test-results 2>/dev/null | grep -oE 'tests="[0-9]+' | grep -oE '[0-9]+' | awk '{n+=$1} END {print n+0}')
    echo "    $count tests ran"
    grep -rhoE 'ANSWER KEY: .*' app/build/test-results 2>/dev/null | sort -u | sed 's/^/    /'
  fi
fi
[ $bad = 0 ] && echo "ALL GOOD" || { echo "NOT GOOD"; exit 1; }
