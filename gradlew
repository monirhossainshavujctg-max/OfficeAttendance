#!/usr/bin/env sh
# Note: If gradle-wrapper.jar is not present in a minimal zip, setup-gradle action or local gradle/Android Studio handles it.
exec gradle "$@"
