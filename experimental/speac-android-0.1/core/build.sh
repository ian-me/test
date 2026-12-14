#!/bin/sh
set -e
cd "$(dirname "$0")"
[ -f go.mod ] || go mod init speaccore
go get github.com/metacubex/mihomo@${MIHOMO:-v1.19.15} golang.org/x/mobile/bind
go install golang.org/x/mobile/cmd/gomobile@latest golang.org/x/mobile/cmd/gobind@latest
export PATH="$PATH:$(go env GOPATH)/bin"
go mod tidy
go get golang.org/x/mobile/bind
gomobile init
gomobile bind -tags "with_gvisor,cmfa" -target android/arm64 -androidapi 29 -o ../app/libs/core.aar .
