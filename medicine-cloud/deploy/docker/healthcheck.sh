#!/bin/bash
set -euo pipefail

port="${1:?service port is required}"
exec 3<>"/dev/tcp/127.0.0.1/${port}"
printf 'GET /actuator/health HTTP/1.0\r\nHost: 127.0.0.1\r\nConnection: close\r\n\r\n' >&3
IFS= read -r status_line <&3
case "${status_line}" in
  *" 200 "*) exit 0 ;;
  *) exit 1 ;;
esac

