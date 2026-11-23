// A client without mods of its own. Its mods/ folder gets the production jars of mod-a and mod-b,
// so Fabric Loader resolves their bundled library versions the way it does in a real installation.

evaluationDependsOn(":mod-a")
evaluationDependsOn(":mod-b")

val prepareMods = tasks.register<Sync>("prepareMods") {
    from(project(":mod-a").tasks.named("remapJar"))
    from(project(":mod-b").tasks.named("remapJar"))
    into(layout.projectDirectory.dir("run/mods"))
}

tasks.named("runClient") {
    group = "e2e"
    dependsOn(prepareMods)
}
