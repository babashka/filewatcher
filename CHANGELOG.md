# Changelog

[babashka.filewatcher](https://github.com/babashka/filewatcher): a file
watcher for babashka and the JVM, inspired by chokidar.

## 0.1.0

First Clojars release.

- Add `:initial`, default `false`. Pass `:initial true` to get `:add` and `:add-dir` for what exists at the start
- Deprecate `:ignore-initial`
- Report a permission change as `:change`
- Remove `:follow-symlinks`. Symbolic links are not followed
- Follow a symbolic link given as the watched path
