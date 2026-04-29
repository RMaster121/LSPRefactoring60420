package org.example

import org.eclipse.lsp4j.launch.LSPLauncher

fun main() {
    val server = LogoLanguageServer()

    val launcher = LSPLauncher.createServerLauncher(server, System.`in`, System.out)

    val listener = launcher.startListening()
    listener.get()
}