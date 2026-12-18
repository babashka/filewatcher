# Changelog

[babashka.filewatcher](https://github.com/babashka/filewatcher): watch files
and directories from babashka and JVM Clojure through [babashka.ffi](https://github.com/babashka/ffi).

## 0.1.0

First Clojars release of `babashka.filewatcher`. It runs in babashka 1.13.220
or newer and on JDK 25 or newer with `org.babashka/ffi` as a dependency.

- Add `:initial`, default `false`. Pass `:initial true` to get `:add` and `:add-dir` for what exists at the start
- Deprecate `:ignore-initial`
- Report a permission change as `:change`
