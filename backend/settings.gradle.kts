pluginManagement {
	repositories {
		// 플러그인 포털은 산출물을 Maven Central로 넘기는데, CI 러너가 거기서 429를 자주 받는다. 구글이 운영하는 Maven Central 미러를 먼저 본다.
		maven("https://maven-central.storage-download.googleapis.com/maven2/")
		gradlePluginPortal()
	}
}

rootProject.name = "santacut"
