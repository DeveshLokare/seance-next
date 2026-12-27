#!/bin/bash
# Compiles and runs all 20 programs with GnuCOBOL inside ONE container and
# compares stdout with data/<program>/expected-run.txt and every file in
# data/<program>/expected-files/ with the file the program wrote.
#   bash run.sh             check
#   bash run.sh --record    write the expected files from the current run
if [ -z "$IN_CONTAINER" ]; then
    here=$(cd "$(dirname "$0")" && pwd)
    command -v cygpath >/dev/null && here=$(cygpath -m "$here")
    MSYS_NO_PATHCONV=1 exec docker run --rm --init -e IN_CONTAINER=1 \
        -v "$here:/w" seance-test bash /w/run.sh "$@" </dev/null
fi

# Fixed clock: SALESRPT, INVSORT and LIBOVER print or use today's date.
export COB_CURRENT_DATE="2024/03/29 09:30:00"
pass=0; fail=0
for src in /w/programs/*.cbl; do
    p=$(basename "$src" .cbl)
    d=/w/data/$p
    t=/tmp/run/$p; mkdir -p "$t/exe"
    find "$d" -maxdepth 1 -type f ! -name stdin.txt ! -name expected-run.txt \
        -exec cp {} "$t/" \; 2>/dev/null
    why=
    case $p in
        DAYCALC)  # subprogram: runs only through ARAGING
            cobc -m -o "$t/exe/$p.so" "$src" 2>"$t/exe/cobc.log" || why=compile ;;
        *)  extra=
            [ $p = ARAGING ] && extra=/w/programs/DAYCALC.cbl
            in=/dev/null; [ -f "$d/stdin.txt" ] && in=$d/stdin.txt
            cobc -x -I /w/programs/copy -o "$t/exe/$p" "$src" $extra \
                2>"$t/exe/cobc.log" || why=compile
            if [ -z "$why" ]; then
                (cd "$t" && timeout 20 "exe/$p" <"$in" >exe/stdout 2>exe/stderr)
                rc=$?
                [ $rc -ge 124 ] && why="exit $rc"
                [ -s "$t/exe/stderr" ] && why="stderr: $(head -1 "$t/exe/stderr")"
                if [ "$1" = --record ]; then
                    cp "$t/exe/stdout" "$d/expected-run.txt"
                    rm -rf "$d/expected-files"
                    for f in $(find "$t" -maxdepth 1 -type f -printf '%f\n'); do
                        [ -f "$d/$f" ] && cmp -s "$d/$f" "$t/$f" && continue
                        # indexed files are binary and not comparable
                        case $f in PARTMAST*|POLMAST*) continue ;; esac
                        mkdir -p "$d/expected-files"; cp "$t/$f" "$d/expected-files/"
                    done
                fi
                cmp -s "$t/exe/stdout" "$d/expected-run.txt" || why="$why stdout differs"
                for f in "$d"/expected-files/*; do
                    [ -f "$f" ] || continue
                    cmp -s "$f" "$t/$(basename "$f")" || why="$why $(basename "$f") differs"
                done
            fi ;;
    esac
    # the image's gcc always warns about _FORTIFY_SOURCE; that is not the program
    grep -v -e _FORTIFY_SOURCE -e 'previous definition' "$t/exe/cobc.log" |
        sed "s/^/    $p: /"
    if [ -z "$why" ]; then echo "PASS $p (exit ${rc:-0})"; pass=$((pass+1))
    else echo "FAIL $p: $why"; fail=$((fail+1)); fi
    rc=
done
echo "$pass passed, $fail failed"
[ $fail -eq 0 ]
