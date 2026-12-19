set -eu
mkdir -p www
python3 convert.py
D=$(mktemp -d)
trap 'rm -rf "$D" check.bin' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$D" Model.java Stats.java Check.java Test.java
for t in Check Test;do java -ea -cp "$D" io.github.khacollab.stairs.$t;done
