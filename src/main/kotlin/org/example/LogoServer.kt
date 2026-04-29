package org.example

import org.eclipse.lsp4j.*
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.*
import java.util.concurrent.CompletableFuture

class LogoTextDocumentService : TextDocumentService {
    private var currentText: String = ""
    private var currentUri: String = ""
    private var currentAst: LogoProgram? = null

    private fun processText(uri: String, text: String) {
        currentText = text
        currentUri = uri

        val lexer = LogoTokenizer(text)
        val tokens = lexer.tokenize()
        val parser = LogoParser(tokens)
        currentAst = parser.parse()
    }

    override fun definition(params: DefinitionParams): CompletableFuture<Either<List<Location>, List<LocationLink>>> {
        return CompletableFuture.supplyAsync {
            val ast = currentAst ?: return@supplyAsync Either.forLeft(emptyList())

            val lineNumber = params.position.line
            val columnNumber = params.position.character

            val lines = currentText.lines()
            if (lineNumber >= lines.size) return@supplyAsync Either.forLeft(emptyList())
            val textLine = lines[lineNumber]

            val word = extractWordAt(textLine, columnNumber)
            if (word.isEmpty()) return@supplyAsync Either.forLeft(emptyList())

            val proc = ast.procedures.find { it.name.equals(word, ignoreCase = true) }

            if (proc != null) {
                val range = Range(
                    Position(proc.nameLine, proc.nameColumn),
                    Position(proc.nameLine, proc.nameColumn + proc.name.length)
                )
                val location = Location(currentUri, range)

                Either.forLeft(listOf(location))
            } else {
                Either.forLeft(emptyList())
            }
        }
    }

    private fun extractWordAt(lineText: String, column: Int): String {
        if (column < 0 || column >= lineText.length) return ""

        var start = column
        while (start > 0 && (lineText[start - 1].isLetterOrDigit() || lineText[start - 1] == '_')) {
            start--
        }

        var end = column
        while (end < lineText.length && (lineText[end].isLetterOrDigit() || lineText[end] == '_')) {
            end++
        }

        return lineText.substring(start, end)
    }

    override fun didOpen(params: DidOpenTextDocumentParams) {
        val uri = params.textDocument.uri
        val codeText = params.textDocument.text
        processText(uri, codeText)
    }

    override fun didChange(params: DidChangeTextDocumentParams) {
        val newText = params.contentChanges.first().text
        processText(params.textDocument.uri, newText)
    }
    override fun didClose(params: DidCloseTextDocumentParams) {}
    override fun didSave(params: DidSaveTextDocumentParams) {}
}

class LogoLanguageServer : LanguageServer, LanguageClientAware {
    private val textService = LogoTextDocumentService()
    private val workspaceService = object : WorkspaceService {
        override fun didChangeConfiguration(params: DidChangeConfigurationParams) {}
        override fun didChangeWatchedFiles(params: DidChangeWatchedFilesParams) {}
    }

    override fun initialize(params: InitializeParams): CompletableFuture<InitializeResult> {
        val capabilities = ServerCapabilities()
        capabilities.textDocumentSync = Either.forLeft(TextDocumentSyncKind.Full)
        capabilities.definitionProvider = Either.forLeft(true)
        return CompletableFuture.completedFuture(InitializeResult(capabilities))
    }

    override fun getTextDocumentService() = textService
    override fun getWorkspaceService() = workspaceService
    override fun connect(client: LanguageClient) {}
    override fun shutdown() = CompletableFuture.completedFuture<Any>(null)
    override fun exit() {}
}