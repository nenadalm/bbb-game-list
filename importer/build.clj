(ns build
  (:require
   [clojure.java.process :as p]
   [clojure.java.io :as io])
  (:import
   [java.io File]
   [java.nio.file Path FileVisitResult Files]))

(def ^:private version (or (System/getenv "OPENCV_VERSION")
                           "4.x"))

(def ^:private ^File dir (io/file "target/opencv"))
(def ^:private ^File build-dir (io/file dir "build"))
(def ^:private ^File opencv-dir (io/file dir (str "opencv-" version)))

(def ^:private ^File output-jar (io/file build-dir "bin/opencv-4150.jar"))

(defn- sh [opts & command]
  (let [exit (-> (apply p/start
                        (merge
                         {:out :inherit
                          :err :inherit}
                         opts)
                        command)
                 p/exit-ref
                 deref)]
    (when (not (zero? exit))
      (throw (ex-info "Command exited with non zero status." {:exit exit})))))

(defn- unzip [src dst]
  (let [dst (.normalize (.toAbsolutePath (.toPath (io/file dst))))]
    (.mkdirs (.toFile dst))
    (with-open [zis (java.util.zip.ZipInputStream. (io/input-stream src))]
      (loop []
        (when-let [entry (.getNextEntry zis)]
          (let [target (.normalize (.resolve dst (.getName entry)))]
            (when-not (.startsWith target dst)
              (throw (ex-info "Blocked Zip Slip" {:entry (.getName entry)})))
            (if (.isDirectory entry)
              (.mkdirs (.toFile target))
              (do
                (.mkdirs (.toFile (.getParent target)))
                (io/copy zis (.toFile target)))))
          (.closeEntry zis)
          (recur))))))

(defn- build-opencv []
  (.mkdirs (io/file build-dir))
  (sh {:dir build-dir}
      "cmake"
      "-DBUILD_LIST=java,core,calib3d,imgcodecs,imgproc,features2d"
      (.getAbsolutePath opencv-dir))
  (sh {:dir build-dir :env {"CMAKE_BUILD_PARALLEL_LEVEL" (str (.availableProcessors (Runtime/getRuntime)))}}
      "cmake" "--build" "."))

(defn build [_]
  (if (.exists output-jar)
    (println "Jar already exists. Skipping...")
    (do
      (when-not (.exists opencv-dir)
        (unzip (str "https://github.com/opencv/opencv/archive/" version ".zip") dir))
      (build-opencv))))

(defn clean [_]
  (when (.exists dir)
    (java.nio.file.Files/walkFileTree
     (.toPath dir)
     (proxy [java.nio.file.SimpleFileVisitor] []
       (visitFile [^Path file ^java.nio.file.attribute.BasicFileAttributes _attrs]
         (Files/deleteIfExists file)
         FileVisitResult/CONTINUE)
       (postVisitDirectory [^Path dir ex]
         (when ex
           (throw ex))
         (Files/deleteIfExists dir)
         FileVisitResult/CONTINUE)))))
