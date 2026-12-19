#!/bin/sh
# Run in the demo root. Leave the changed copy and its test reports under target/.
set -eu
mvn -q test
echo 'Fixed decorator: both tests passed.'

copy=$(mktemp -d target/no-cleanup.XXXXXX)
cp -R src pom.xml "$copy/"
file=src/main/java/example/mdc/RequestIdDecorator.java
test "$(grep -Fc 'install(previous);' "$file")" = 1
sed 's/install(previous);/\/\/ Deliberately omit restoration./' "$file" > "$copy/$file"

if (cd "$copy" && mvn -q test) > "$copy/run.log" 2>&1; then
    echo 'Unexpected pass with cleanup removed.' >&2
    exit 1
fi
report="$copy/target/surefire-reports/example.mdc.CleanupTest.txt"
if ! grep -Fq 'Tests run: 2, Failures: 1, Errors: 0, Skipped: 0' "$report" ||
   ! grep -Fq 'workerIsCleanBetweenRequests' "$report" ||
   ! grep -Fq 'MDC left behind by the tagged task ==> expected: <null> but was: <demo-17>' "$report"; then
    cat "$copy/run.log" >&2
    exit 1
fi
echo 'Without cleanup: repliesLookRight passed.'
echo 'Without cleanup: workerIsCleanBetweenRequests caught demo-17 instead of null.'
echo "Changed copy and failure report: $copy"
