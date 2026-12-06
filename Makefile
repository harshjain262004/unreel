.PHONY: install build test run uninstall logs clean

install:
	./gradlew installDebug

build:
	./gradlew assembleDebug

test:
	./gradlew testDebugUnitTest

run: install
	adb shell am start -n app.unreel/.ui.MainActivity

uninstall:
	adb uninstall app.unreel

logs:
	adb logcat --pid=$$(adb shell pidof -s app.unreel)

clean:
	./gradlew clean
