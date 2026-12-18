# babashka.filewatcher

[![Clojars Project](https://img.shields.io/clojars/v/org.babashka/filewatcher.svg)](https://clojars.org/org.babashka/filewatcher)
[![bb compatible](https://raw.githubusercontent.com/babashka/babashka/master/logo/badge.svg)](https://book.babashka.org#badges)

Watch files and directories from [babashka](https://babashka.org), with the
same event types on macOS, Linux, and Windows. Modeled after
[chokidar](https://github.com/paulmillr/chokidar), built on
[babashka.ffi](https://github.com/babashka/ffi).

The watcher learns about changes from a backend. Each operating system has
its own: FSEvents on macOS, inotify on Linux, and `ReadDirectoryChangesW`
on Windows. The polling backend works everywhere. Pass `:use-polling true`
to use it.

## Status

Needs babashka 1.13.220 or newer.

## Install

Add the library to `bb.edn` or `deps.edn`:

```clojure
{:deps {org.babashka/filewatcher {:mvn/version "0.1.0"}}}
```

### On the JVM

The same dependency works on the JVM. It pulls in `org.babashka/ffi`, which
uses the Java FFM API, so:

- JDK 25 or newer.
- Start the JVM with `--enable-native-access=ALL-UNNAMED`, or set the
  `Enable-Native-Access` manifest attribute in an uberjar. Without the flag,
  modern JDKs warn, and a future JDK release refuses the calls.

For example, in `deps.edn`:

```clojure
{:deps {org.babashka/filewatcher {:mvn/version "0.1.0"}}
 :aliases {:run {:jvm-opts ["--enable-native-access=ALL-UNNAMED"]}}}
```

```
clojure -M:run -e "(require '[babashka.filewatcher :as fw]) (fw/watch \".\" prn)"
```

Nothing else is needed on any platform: FSEvents, inotify, and
`ReadDirectoryChangesW` are part of the operating system.

## Usage

```clojure
(require '[babashka.filewatcher :as fw])

(def watcher
  (fw/watch "src" (fn [event] (prn event))))
;; {:type :ready}

(spit "src/app.clj" "(ns app)")
;; {:type :change, :path "src/app.clj"}

(fw/close watcher)
```

The `watch` function takes one path or a collection of paths, each a file or
a directory, and returns a watcher. Pass the watcher to `close` to stop it.

The callback receives one event map at a time, in order, on the watcher's
thread.

### Events

The watcher keeps a copy of the directory tree. When the backend reports a
change, the watcher reads the directory again and compares it with the copy.
The differences are the events, so every backend gives the same events.

| `:type` | when |
|---|---|
| `:add` | a file appeared |
| `:change` | a file's size or modification time changed |
| `:unlink` | a file disappeared |
| `:add-dir` | a directory appeared |
| `:unlink-dir` | a directory disappeared, after the `:unlink` of what it held |
| `:ready` | the first scan is complete |
| `:error` | something failed; the exception is under `:error` |

A chmod is not reported currently. In chokidar it reports `change`.

The `:path` of an event starts with the watched path as given. Watching
`"src"` gives `"src/app.clj"`.

The watcher collects changes to one path for `:delay-ms` milliseconds
(default 50). It then reports one result for the path. A file moved onto
another file reports one `:change` for the target. A directory removed with
its contents reports `:unlink` for each file, deepest first, then
`:unlink-dir`.

### Options

```clojure
(fw/watch "src" handler
          {:ignored [#"node_modules" "**.log"]
           :depth 2
           :await-write-finish true})
```

| option | meaning | default |
|---|---|---|
| `:ignored` | a predicate over the path, a regex, a glob, or a collection of these; the watcher does not enter an ignored directory | none |
| `:initial` | report what exists at the start as `:add` and `:add-dir` | `false` |
| `:depth` | the number of subdirectory levels to enter; `0` watches the entries of the path itself | unlimited |
| `:follow-symlinks` | stat through symbolic links, so a link is watched as the file it points at | `false` |
| `:await-write-finish` | `true`, or `{:stability-threshold ms :poll-interval ms}`: hold `:add` and `:change` until the size and modification time stay the same for the threshold (default 2000 ms, checked every 100) | `false` |
| `:atomic` | hide editor temporary files, such as names that end in `~` or `.swp`, and report a file replaced through a rename as one `:change` | `true`, `false` with polling |
| `:use-polling` | compare the tree every `:interval` ms instead of listening to the operating system; for network and container file systems | `false` |
| `:interval` | the polling interval in ms | `100` |
| `:delay-ms` | how long to collect changes to a path before reporting them | `50` |
| `:persistent` | keep the process alive until `close` | `true` |

The `watched` function returns what the watcher knows. It maps each watched
directory to the names in that directory.

The options and their defaults are chokidar's, with two exceptions.

The `:initial` option is `false` here, where chokidar reports what exists at
the start. Set `:initial true` for chokidar's behavior.

The `:follow-symlinks` option is `false` here, where chokidar follows
symbolic links.
A watcher that follows links can walk into a tree you did not point it at.
Set `:follow-symlinks true` for chokidar's behavior.

## Migrating from the pods

Replace `pod-babashka-fswatcher` or `pod-babashka-filewatcher` with this
library. For example, with fswatcher:

```clojure
;; before
(pods/load-pod 'org.babashka/fswatcher "0.0.7")
(require '[pod.babashka.fswatcher :as fw])
(fw/watch "src" (fn [e] (when (#{:write :write|chmod} (:type e)) (build)))
          {:recursive true})
@(promise)

;; after
(require '[babashka.filewatcher :as fw])
(fw/watch "src" (fn [e] (when (= :change (:type e)) (build))))
```

Map the pod event types to these:

| pod | `babashka.filewatcher` |
|---|---|
| `:create` | `:add`, or `:add-dir` for a directory |
| `:write`, `:write\|chmod`, `:notice/write` | `:change` |
| `:chmod` | none, a permission change alone reports nothing |
| `:remove`, `:notice/remove` | `:unlink`, or `:unlink-dir` for a directory |
| `:rename` | `:unlink` for the old path and `:add` for the new path |
| `:error` | `:error`, with the exception under `:error` |

Other differences:

- Call `close` instead of `unwatch`.
- A `:ready` event arrives once after the first scan, without a `:path`.
- The watcher keeps the process alive. Drop `@(promise)`.
- Directories are watched recursively. Pass `:depth 0` for fswatcher's
  default.
- The `:path` of an event starts with the watched path as given, as in
  fswatcher.
  pod-babashka-filewatcher reported absolute paths.

## Tests

The suite is the contract: one set of file operations, one expected stream
of events, run on every backend.

```
bb test:bb         # the backend of this operating system
bb test:polling    # the polling backend, the reference
bb test:jvm        # the same suite on the JVM, with org.babashka/ffi from Clojars
```

## License

MIT, see [LICENSE](LICENSE).
