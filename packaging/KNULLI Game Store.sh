#!/bin/sh
set -eu
PORT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
APP_DIR="$PORT_DIR/knulli-game-store"
BIN="$APP_DIR/knulli-game-store"
if [ ! -x "$BIN" ]; then
    echo "KNULLI Game Store executable missing: $BIN" >&2
    exit 1
fi
cd "$APP_DIR"
export SDL_VIDEO_CENTERED=1
exec "$BIN"