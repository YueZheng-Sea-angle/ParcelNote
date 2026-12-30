#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/test
javac -Xlint:-options -encoding UTF-8 --release 8 -d build/test app/src/cn/local/parcels/{Book,Rules}.java tests/BookTest.java
java -Dstdout.encoding=UTF-8 -cp build/test cn.local.parcels.BookTest
