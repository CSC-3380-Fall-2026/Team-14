#!/usr/bin/env bash

set -e
cd "$(dirname "$0")"

# load api keys
if [ ! -f .env ]; then
    echo "Missing .env file. Copy .env.example to .env and add your API keys."
    exit 1
fi

set -a
source .env
set +a

# check required api keys
if [ -z "$GEOAPIFY_API_KEY" ] || [ -z "$SERPAPI_KEY" ]; then
    echo "Please add both API keys to the .env file."
    exit 1
fi

# start backend
bash gradlew bootRun
