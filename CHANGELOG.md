# Changelog

[babashka.filewatcher](https://github.com/babashka/filewatcher): a file
watcher for babashka and the JVM, inspired by chokidar.

## Unreleased

- Watch a path that does not exist yet. It reports `:add` or `:add-dir` once it appears
- The `watch` function no longer throws on a path that does not exist
- Keep watching a watched path that is removed. It reports `:unlink` or `:unlink-dir` on removal and `:add` or `:add-dir` when it comes back
- Throw on a watched path that is a broken symbolic link
- Fix: on Linux, keep reporting a watched file after it is replaced through a rename
- Fix: a watched file that turns into a directory reports what the directory holds
- Fix: a watched path inside another watched path counts `:depth` from itself after it is removed and comes back

## 0.1.0

First Clojars release.

- Add `:initial`, default `false`. Pass `:initial true` to get `:add` and `:add-dir` for what exists at the start
- Deprecate `:ignore-initial`
- Report a permission change as `:change`
- Remove `:follow-symlinks`. Symbolic links are not followed
- Follow a symbolic link given as the watched path
