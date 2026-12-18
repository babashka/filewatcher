# Table of contents
-  [`babashka.filewatcher`](#babashka.filewatcher)  - Watch files and directories for changes, with the same events on every operating system.
    -  [`close`](#babashka.filewatcher/close) - Stops <code>watcher</code>.
    -  [`watch`](#babashka.filewatcher/watch) - Watches <code>paths</code> and calls <code>f</code> with an event map for each change.
    -  [`watched`](#babashka.filewatcher/watched) - Returns a map from each directory <code>watcher</code> watches, as given to [<code>watch</code>](#babashka.filewatcher/watch), to the sorted names of its entries.

-----
# <a name="babashka.filewatcher">babashka.filewatcher</a>


Watch files and directories for changes, with the same events on every
  operating system.

      (require '[babashka.filewatcher :as fw])

      (def w (fw/watch "src" (fn [event] (prn event))))
      ;; {:type :ready}
      ;; {:type :change, :path "src/app.clj"}

      (fw/close w)




## <a name="babashka.filewatcher/close">`close`</a>
``` clojure
(close watcher)
```
Function.

Stops `watcher`. No events follow. Returns `nil`.
<p><sub><a href="https://github.com/babashka/filewatcher/blob/main/src/babashka/filewatcher.clj#L129-L132">Source</a></sub></p>

## <a name="babashka.filewatcher/watch">`watch`</a>
``` clojure
(watch paths f)
(watch paths f opts)
```
Function.

Watches `paths` and calls `f` with an event map for each change.
  `paths` is one path or a collection of paths, each a file or a
  directory. A path that does not exist is watched once it appears.
  Returns a watcher. Pass it to [`close`](#babashka.filewatcher/close) to stop watching.

  Events are maps with `:type` and `:path`. The `:path` starts with the
  watched path as given. The event types are:

  - `:add`, `:change`, `:unlink` for a file
  - `:add-dir`, `:unlink-dir` for a directory
  - `:ready` once, after the first scan
  - `:error` with an `:error` key, for a failure in the watcher or in `f`

  The function `f` runs on the watcher's thread, one event at a time, in
  order.

  Options:

  - `:ignored`: a predicate over the path, a regex, a glob string, or a
    collection of these. The watcher does not enter an ignored directory.
  - `:initial`: `true` reports what exists when the watch starts as `:add`
    and `:add-dir` events. Default `false`.
  - `:depth`: how many levels of subdirectories to enter. With `0`, only
    the entries of the paths are watched. Default unlimited.
  - `:await-write-finish`: `true`, or
    `{:stability-threshold ms :poll-interval ms}`, holds `:add` and
    `:change` for a file until its size and time stop changing for
    `:stability-threshold` ms (default 2000, checked every 100). Default
    `false`.
  - `:atomic`: `true` hides editor temp files and reports a file replaced
    by a rename as one `:change`. Default `true`, except with
    `:use-polling`.
  - `:use-polling`: `true` compares the tree every `:interval` ms instead
    of listening to the operating system. Use for network and container
    file systems.
  - `:interval`: ms between two polls, and between two checks of a missing
    path. Default 100.
  - `:delay-ms`: how long to collect changes to a path before reporting
    them. Default 50.
  - `:persistent`: `true` keeps the process alive until [`close`](#babashka.filewatcher/close). Default
    `true`. With `false` the process can end while the watcher runs.
<p><sub><a href="https://github.com/babashka/filewatcher/blob/main/src/babashka/filewatcher.clj#L49-L127">Source</a></sub></p>

## <a name="babashka.filewatcher/watched">`watched`</a>
``` clojure
(watched watcher)
```
Function.

Returns a map from each directory `watcher` watches, as given to
  [`watch`](#babashka.filewatcher/watch), to the sorted names of its entries.
<p><sub><a href="https://github.com/babashka/filewatcher/blob/main/src/babashka/filewatcher.clj#L134-L138">Source</a></sub></p>
