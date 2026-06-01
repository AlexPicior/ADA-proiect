#!/bin/sh
set -e
cat > /app/build/env-config.js <<EOF
window.REACT_APP_API_URL = "${REACT_APP_API_URL:-}";
EOF
exec serve -s /app/build -l 3000
