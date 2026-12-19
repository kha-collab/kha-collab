set -eu
D=$(mktemp -d)
trap 'rm -rf "$D"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$D" Pulse.java Replay.java PulseTest.java
java -ea -cp "$D" io.github.khacollab.stairs.PulseTest
java -cp "$D" io.github.khacollab.stairs.Replay "$@"
