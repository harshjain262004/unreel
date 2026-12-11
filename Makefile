.PHONY: install build test run uninstall logs inspector-log release install-release grant uninstall-release clean

install:
	./gradlew installDebug

build:
	./gradlew assembleDebug

test:
	./gradlew testDebugUnitTest

run: install
	adb shell am start -n app.unreel.debug/app.unreel.ui.MainActivity

uninstall:
	adb uninstall app.unreel.debug

logs:
	adb logcat --pid=$$(adb shell pidof -s app.unreel.debug)

inspector-log:
	adb exec-out run-as app.unreel.debug cat files/inspector.log

release:
	./gradlew assembleRelease
	@echo app/build/outputs/apk/release/app-release.apk

install-release: release
	adb install -r app/build/outputs/apk/release/app-release.apk
	$(MAKE) grant

grant:
	adb shell pm grant app.unreel android.permission.WRITE_SECURE_SETTINGS

uninstall-release:
	adb uninstall app.unreel

clean:
	./gradlew clean
