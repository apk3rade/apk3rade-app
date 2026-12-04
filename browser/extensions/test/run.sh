#!/bin/sh
# Headless-Chrome tests for the extensions. Needs node and google-chrome.
cd "$(dirname "$0")"
echo reader/en;  node harness.js ../reader en-wiki.html /tmp/t1.html reader-hook.js
echo reader/ar;  node harness.js ../reader ar-article.html /tmp/t2.html reader-hook.js
echo reader/home-page-no-button; node harness.js ../reader bbc-home.html /tmp/t3.html reader-hook.js
echo ytplus;     node harness.js ../ytplus ytmock.html /tmp/t4.html yt-hook.js
