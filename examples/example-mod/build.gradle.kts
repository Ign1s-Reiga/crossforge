// 暫定のビルド設定。共通コードが API だけでコンパイルできることを確かめるために置いている。
// CLI が動くようになったら、このファイルは削除して ./crossforge build に置き換える。

sourceSets {
    main {
        java.setSrcDirs(listOf("src/common/java"))
        resources.setSrcDirs(listOf("src/common/resources"))
    }
}

dependencies {
    compileOnly(project(":crossforge-core"))
    compileOnly(project(":crossforge-item-data"))
    compileOnly(project(":crossforge-events"))
    compileOnly(project(":crossforge-registry"))
}
