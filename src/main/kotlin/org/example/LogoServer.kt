package org.example

import org.eclipse.lsp4j.*
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.*
import java.util.concurrent.CompletableFuture

class LogoTextDocumentService : TextDocumentService {
    private var currentText: String = ""
    private var currentUri: String = ""
    private var currentAst: LogoProgram? = null
    private var currentTokens: List<TokenModel> = emptyList()

    private fun processText(uri: String, text: String) {
        currentText = text
        currentUri = uri

        val logoTokenizer = LogoTokenizer(text)
        currentTokens = logoTokenizer.tokenize()
        val parser = LogoParser(currentTokens)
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
                return@supplyAsync Either.forLeft(listOf(Location(currentUri, range)))
            }

            val variable = ast.variables.find { it.name.equals(word, ignoreCase = true) }

            if (variable != null) {
                val range = Range(
                    Position(variable.nameLine, variable.nameColumn),
                    Position(variable.nameLine, variable.nameColumn + variable.name.length)
                )
                return@supplyAsync Either.forLeft(listOf(Location(currentUri, range)))
            }

            return@supplyAsync Either.forLeft(emptyList())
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

    override fun semanticTokensFull(params: SemanticTokensParams): CompletableFuture<SemanticTokens> {
        return CompletableFuture.supplyAsync {
            val encodedData = mutableListOf<Int>()

            var prevLine = 0
            var prevColumn = 0

            for (token in currentTokens) {
                val tokenTypeIndex = SemanticTokensHelper.getTokenTypeIndex(token.type, token.text)

                // Ignore unknown tokens
                if (tokenTypeIndex == -1 || token.type == TokenType.EOF) continue

                // Calculate position difference
                val deltaLine = token.line - prevLine
                val deltaColumn = if (deltaLine == 0) token.column - prevColumn else token.column
                val length = token.text.length

                encodedData.add(deltaLine)           // 1. How may lines down
                encodedData.add(deltaColumn)         // 2. How many cols right
                encodedData.add(length)              // 3. Length of the word
                encodedData.add(tokenTypeIndex)      // 4. Number of color (from helper)
                encodedData.add(0)                   // 5. Modificators (like bold) - we don't use it, so 0

                prevLine = token.line
                prevColumn = token.column
            }

            SemanticTokens(encodedData)
        }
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

        val legend = SemanticTokensLegend(SemanticTokensHelper.tokenTypesLegend, emptyList())
        val semanticTokensWithRegistrationOptions = SemanticTokensWithRegistrationOptions()
        semanticTokensWithRegistrationOptions.legend = legend
        semanticTokensWithRegistrationOptions.setFull(true) // Handle whole file at once

        capabilities.semanticTokensProvider = semanticTokensWithRegistrationOptions

        return CompletableFuture.completedFuture(InitializeResult(capabilities))
    }

    override fun getTextDocumentService() = textService
    override fun getWorkspaceService() = workspaceService
    override fun connect(client: LanguageClient) {}
    override fun shutdown() = CompletableFuture.completedFuture<Any>(null)
    override fun exit() {}
}