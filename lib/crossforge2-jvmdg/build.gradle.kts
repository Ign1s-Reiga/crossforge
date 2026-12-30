// 前提MODに入れる、JvmDowngrader の補助クラス（設計書 25 章の 4 節）。下げてパッケージを移すところは、ほかの共通コードと同じ
tasks.jar {
    val stubs = zipTree(configurations["downgraderStubs"].elements.map { it.single() })
    val licenses = listOf("LICENSE.md", "license/LGPLv2.1.md", "license/COMMERCIAL.md")
    // LICENSE は CrossForge 自身のもの。残りは、ゲームで使わないもの
    exclude("LICENSE", "META-INF/MANIFEST.MF", "META-INF/services/xyz.*", "META-INF/coverage/**")
    from(stubs) { exclude(licenses + "license/CLA.md") }
    into("META-INF/jvmdowngrader") {
        from(stubs) { include(licenses) }
        from("NOTICE.md") { expand("version" to libs.versions.jvmdowngrader.get()) }
        from("Unicode-3.0.txt") { into("license") }
        includeEmptyDirs = false
    }
}

// 使うのは下げた組だけ
(components["java"] as AdhocComponentWithVariants).apply {
    for (name in listOf("apiElements", "runtimeElements", "sourcesElements")) {
        withVariantsFromConfiguration(configurations[name]) { skip() }
    }
}
