# Importer

Downloads game list from various sites and enriches it with data from https://boardgamegeek.com/

## requirements

### Fedora

```shell
dnf install --setopt=install_weak_deps=False cmake libavif-devel
clojure -T:build build
```

## Import data

First you need to have [cli-tools](https://clojure.org/guides/getting_started#_installation_on_linux) installed. Then run following script to put game data into data.cljs.

```shell
clojure -X:opencv app.core/create-data
```

Note that all requests are cached indefinitely and in order to redownload something, cache has to be cleared using:

```shell
rm -rf ./resources/.cache/url/*
```
