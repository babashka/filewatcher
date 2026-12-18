(ns babashka.filewatcher
  "Watch files and directories for changes, with the same events on every
  operating system.

      (require '[babashka.filewatcher :as fw])

      (def w (fw/watch \"src\" (fn [event] (prn event))))
      ;; {:type :ready}
      ;; {:type :change, :path \"src/app.clj\"}

      (fw/close w)"
  (:require [babashka.filewatcher.impl.core :as core]
            [babashka.filewatcher.impl.polling :as polling]
            [babashka.fs :as fs]
            [clojure.string :as str]))

(defrecord Watcher [paths])

(def ^:private os
  (let [name (System/getProperty "os.name")]
    (cond (str/starts-with? name "Mac") :mac
          (str/starts-with? name "Linux") :linux
          (str/starts-with? name "Windows") :windows
          :else :other)))

(def ^:private os-backend
  (case os
    :mac (requiring-resolve 'babashka.filewatcher.impl.fsevents/make-backend)
    :linux (requiring-resolve 'babashka.filewatcher.impl.inotify/make-backend)
    :windows (requiring-resolve 'babashka.filewatcher.impl.windows/make-backend)
    polling/make-backend))

(defn- backend-fn [{:keys [use-polling]}]
  (if use-polling polling/make-backend os-backend))

(defn- root [p]
  (let [given (str p)
        abs (str (fs/normalize (fs/absolutize given)))
        abs (if (fs/sym-link? abs)
              (try (str (fs/real-path abs))
                   (catch java.io.IOException _
                     (throw (ex-info (str "filewatcher: broken symbolic link: " given)
                                     {:path given}))))
              abs)]
    {:given given :abs abs :prefix (str abs fs/file-separator)}))

(def ^:private default-awf {:stability-threshold 2000 :poll-interval 100})

(defn watch
  "Watches `paths` and calls `f` with an event map for each change.
  `paths` is one path or a collection of paths, each a file or a
  directory. A path that does not exist is watched once it appears.
  Returns a watcher. Pass it to [[close]] to stop watching.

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
  - `:persistent`: `true` keeps the process alive until [[close]]. Default
    `true`. With `false` the process can end while the watcher runs."
  ([paths f] (watch paths f nil))
  ([paths f opts]
   (let [paths (if (or (string? paths) (not (coll? paths))) [paths] (vec paths))
         _ (when (empty? paths)
             (throw (ex-info "filewatcher: watch needs at least one path" {})))
         opts (merge {:atomic (not (:use-polling opts)) :interval 100 :delay-ms 50
                      :persistent true}
                     opts)
         awf (let [a (:await-write-finish opts)]
               (cond (map? a) (merge default-awf a)
                     a default-awf))
         roots (mapv root paths)
         w {:f f
            :roots roots
            :ignored (core/ignore-fn (:ignored opts))
            :report-initial (if (contains? opts :initial)
                              (:initial opts)
                              (false? (:ignore-initial opts)))
            :depth (:depth opts)
            :await-write-finish awf
            :atomic (:atomic opts)
            :delay-ms (:delay-ms opts)
            :interval (:interval opts)
            :persistent (:persistent opts)
            :queue (java.util.concurrent.LinkedBlockingQueue.)
            :tree (atom {})
            :file-roots (atom {})
            :pending (atom {})
            :held (atom {})
            :awf (atom {})
            :missing (atom {})
            :initial (atom true)
            :running (atom true)
            :thread (atom nil)}
         w (assoc w :backend ((backend-fn opts) w opts))]
     (core/start! w)
     (with-meta (->Watcher (mapv :given roots)) {::impl w}))))

(defn close
  "Stops `watcher`. No events follow. Returns `nil`."
  [watcher]
  (core/stop! (::impl (meta watcher))))

(defn watched
  "Returns a map from each directory `watcher` watches, as given to
  [[watch]], to the sorted names of its entries."
  [watcher]
  (core/watched (::impl (meta watcher))))
