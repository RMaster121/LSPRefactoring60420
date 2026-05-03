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

    private var client: LanguageClient? = null

    private fun processText(uri: String, text: String) {
        currentText = text
        currentUri = uri

        val logoTokenizer = LogoTokenizer(text)
        currentTokens = logoTokenizer.tokenize()
        val parser = LogoParser(currentTokens)
        currentAst = parser.parse()

        val diagnostics = mutableListOf<Diagnostic>()

        for ((index, token) in currentTokens.withIndex()) {
            if (token.type == TokenType.UNKNOWN) {
                val range = Range(
                    Position(token.line, token.column),
                    Position(token.line, token.column + token.text.length)
                )

                val diagnostic = Diagnostic(
                    range,
                    "Unknown char: '${token.text}'",
                    DiagnosticSeverity.Error,
                    "LogoLSP"
                )
                diagnostics.add(diagnostic)
            }

            if (token.type == TokenType.IDENTIFIER) {
                val prevToken = if (index > 0) currentTokens[index - 1] else null

                val isProcedureDef = prevToken?.text?.uppercase() == "TO"
                val isVariableDef = prevToken?.type == TokenType.QUOTE
                val isVariableUsage = prevToken?.type == TokenType.COLON
                val isMakeKeyword = token.text.uppercase() == "MAKE"

                if (!isProcedureDef && !isVariableDef && !isVariableUsage && !isMakeKeyword) {
                    val procExists =
                        currentAst?.procedures?.any { it.name.equals(token.text, ignoreCase = true) } == true

                    if (!procExists) {
                        val range = Range(
                            Position(token.line, token.column),
                            Position(token.line, token.column + token.text.length)
                        )
                        diagnostics.add(
                            Diagnostic(
                                range,
                                "Unknown token: '${token.text}'",
                                DiagnosticSeverity.Error,
                                "LogoLSP"
                            )
                        )
                    }
                }
            }
        }

        client?.publishDiagnostics(PublishDiagnosticsParams(uri, diagnostics))
    }

    override fun completion(position: CompletionParams): CompletableFuture<Either<List<CompletionItem>, CompletionList>> {
        return CompletableFuture.supplyAsync {
            val completions = mutableListOf<CompletionItem>()

            LogoLanguage.DICTIONARY.keys.forEach { command ->
                val item = CompletionItem(command)
                item.kind = CompletionItemKind.Keyword
                item.detail = "Built-in LOGO command"
                completions.add(item)
            }

            currentAst?.procedures?.forEach { proc ->
                val item = CompletionItem(proc.name)
                item.kind = CompletionItemKind.Function
                item.detail = "User-defined procedure"
                completions.add(item)
            }

            currentAst?.variables?.forEach { variable ->
                val item = CompletionItem(":" + variable.name)
                item.kind = CompletionItemKind.Variable
                item.detail = "User-defined variable"
                completions.add(item)
            }

            Either.forLeft(completions)
        }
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

            val declaration: Declaration? =
                ast.procedures.find { it.name.equals(word, ignoreCase = true) } ?: ast.variables.find {
                    it.name.equals(
                        word,
                        ignoreCase = true
                    )
                }

            if (declaration != null) {
                val range = Range(
                    Position(declaration.nameLine, declaration.nameColumn),
                    Position(declaration.nameLine, declaration.nameColumn + declaration.name.length)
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
                val tokenTypeIndex = SemanticTokensHelper.getTokenTypeIndex(token.type)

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

    fun setClient(languageClient: LanguageClient) {
        this.client = languageClient
    }

    override fun didOpen(params: DidOpenTextDocumentParams) {
        val uri = params.textDocument.uri
        val codeText = params.textDocument.text
        processText(uri, codeText)
    }

    override fun hover(params: HoverParams): CompletableFuture<Hover> {
        return CompletableFuture.supplyAsync {
            val ast = currentAst ?: return@supplyAsync null

            val lineNumber = params.position.line
            val columnNumber = params.position.character

            val lines = currentText.lines()
            if (lineNumber >= lines.size) return@supplyAsync null
            val textLine = lines[lineNumber]

            val word = extractWordAt(textLine, columnNumber)
            if (word.isEmpty()) return@supplyAsync null

            val tokenType = LogoLanguage.DICTIONARY[word.uppercase()]
            if (tokenType != null) {
                val markup = MarkupContent(MarkupKind.MARKDOWN, "**$word**\n\nBuilt-in command of LOGO.")
                return@supplyAsync Hover(markup)
            }

            val declaration: Declaration? =
                ast.procedures.find { it.name.equals(word, ignoreCase = true) } ?: ast.variables.find {
                    it.name.equals(
                        word,
                        ignoreCase = true
                    )
                }

            if (declaration != null) {
                val typeName = if (declaration is ProcedureDeclaration) "Procedure" else "Variable"

                val humanReadableLine = declaration.nameLine + 1

                val definedLineText = lines.getOrNull(declaration.nameLine)?.trim() ?: ""

                val markdownText =
                    """
                        **${declaration.name}**
                        
                        $typeName defined by the user in line $humanReadableLine.
                        ```logo
                        $definedLineText
                        ```
                    """.trimIndent()

                val markup = MarkupContent(MarkupKind.MARKDOWN, markdownText)
                return@supplyAsync Hover(markup)
            }

            null
        }

    }

    override fun rename(params: RenameParams): CompletableFuture<WorkspaceEdit> {
        return CompletableFuture.supplyAsync {
            val ast = currentAst ?: return@supplyAsync null

            val newName = params.newName

            val lineNumber = params.position.line
            val columnNumber = params.position.character

            val lines = currentText.lines()
            if (lineNumber >= lines.size) return@supplyAsync null
            val textLine = lines[lineNumber]

            val word = extractWordAt(textLine, columnNumber)
            if (word.isEmpty()) return@supplyAsync null

            // Check if we declared it (to avoid renaming system declarations)
            val isDeclaration = ast.procedures.any { it.name.equals(word, ignoreCase = true) } ||
                    ast.variables.any { it.name.equals(word, ignoreCase = true) }

            if (!isDeclaration) return@supplyAsync null

            val edits = mutableListOf<TextEdit>()

            for (token in currentTokens) {
                if (token.text.equals(word, ignoreCase = true)) {

                    val range = Range(
                        Position(token.line, token.column),
                        Position(token.line, token.column + token.text.length)
                    )

                    edits.add(TextEdit(range, newName))
                }
            }

            val changes = mapOf(params.textDocument.uri to edits)
            WorkspaceEdit(changes)
        }
    }

    override fun documentSymbol(params: DocumentSymbolParams): CompletableFuture<List<Either<SymbolInformation, DocumentSymbol>>> {
        return CompletableFuture.supplyAsync {
            val ast = currentAst ?: return@supplyAsync emptyList()
            val symbols = mutableListOf<Either<SymbolInformation, DocumentSymbol>>()

            ast.procedures.forEach { proc ->
                val range = Range(Position(proc.nameLine, proc.nameColumn), Position(proc.nameLine, proc.nameColumn + proc.name.length))
                val symbol = SymbolInformation(proc.name, SymbolKind.Function, Location(currentUri, range))
                symbols.add(Either.forLeft(symbol))
            }

            ast.variables.forEach { variable ->
                val range = Range(Position(variable.nameLine, variable.nameColumn), Position(variable.nameLine, variable.nameColumn + variable.name.length))
                val symbol = SymbolInformation(variable.name, SymbolKind.Variable, Location(currentUri, range))
                symbols.add(Either.forLeft(symbol))
            }

            symbols
        }
    }

    override fun references(params: ReferenceParams): CompletableFuture<List<Location>> {
        return CompletableFuture.supplyAsync {
            val lineNumber = params.position.line
            val columnNumber = params.position.character

            val lines = currentText.lines()
            if (lineNumber >= lines.size) return@supplyAsync emptyList()

            val word = extractWordAt(lines[lineNumber], columnNumber)
            if (word.isEmpty()) return@supplyAsync emptyList()

            val locations = mutableListOf<Location>()

            for (token in currentTokens) {
                if (token.text.equals(word, ignoreCase = true)) {
                    val range = Range(
                        Position(token.line, token.column),
                        Position(token.line, token.column + token.text.length)
                    )
                    locations.add(Location(currentUri, range))
                }
            }

            locations
        }
    }

    override fun codeAction(params: CodeActionParams): CompletableFuture<List<Either<Command, CodeAction>>> {
        return CompletableFuture.supplyAsync {
            val actions = mutableListOf<Either<Command, CodeAction>>()
            for (diagnostic in params.context.diagnostics) {
                val msg: String = diagnostic.message.left
                if (msg.contains("Unknown token") || msg.contains("Unknown char")) {

                    val startLine = diagnostic.range.start.line
                    val startCol = diagnostic.range.start.character
                    val endCol = diagnostic.range.end.character
                    val lineText = currentText.lines().getOrNull(startLine) ?: continue
                    val badWord = lineText.substring(startCol, endCol).uppercase()

                    val firstLetter = badWord.firstOrNull() ?: continue
                    val suggestions = LogoLanguage.DICTIONARY.keys.filter { it.startsWith(firstLetter) }.take(3)

                    for (suggestion in suggestions) {
                        val action = CodeAction("Repair: Change to '$suggestion'")
                        action.kind = CodeActionKind.QuickFix
                        action.diagnostics = listOf(diagnostic)

                        val edit = TextEdit(diagnostic.range, suggestion)
                        val workspaceEdit = WorkspaceEdit(mapOf(params.textDocument.uri to listOf(edit)))
                        action.edit = workspaceEdit

                        actions.add(Either.forRight(action))
                    }
                }
            }
            actions
        }
    }

    override fun documentHighlight(params: DocumentHighlightParams): CompletableFuture<List<DocumentHighlight>> {
        return CompletableFuture.supplyAsync {
            val lineNumber = params.position.line
            val columnNumber = params.position.character

            val lines = currentText.lines()
            if (lineNumber >= lines.size) return@supplyAsync emptyList()

            val word = extractWordAt(lines[lineNumber], columnNumber)
            if (word.isEmpty()) return@supplyAsync emptyList()

            val highlights = mutableListOf<DocumentHighlight>()

            for (token in currentTokens) {
                if (token.text.equals(word, ignoreCase = true)) {
                    val range = Range(
                        Position(token.line, token.column),
                        Position(token.line, token.column + token.text.length)
                    )

                    highlights.add(DocumentHighlight(range, DocumentHighlightKind.Read))
                }
            }

            highlights
        }
    }

    override fun formatting(params: DocumentFormattingParams): CompletableFuture<List<TextEdit>> {
        return CompletableFuture.supplyAsync {
            val lines = currentText.lines()
            if (lines.isEmpty()) return@supplyAsync emptyList()

            val tabSize = params.options.tabSize
            var currentIndent = 0
            val formattedLines = mutableListOf<String>()

            for (line in lines) {
                val trimmed = line.trim()

                if (trimmed.isEmpty()) {
                    formattedLines.add("")
                    continue
                }

                if (trimmed.uppercase() == "END" || trimmed.startsWith("]")) {
                    currentIndent = maxOf(0, currentIndent - 1)
                }

                val indentSpaces = " ".repeat(currentIndent * tabSize)
                formattedLines.add(indentSpaces + trimmed)

                val firstWord = trimmed.split(Regex("\\s+")).firstOrNull()?.uppercase()
                if (firstWord == "TO" || trimmed.endsWith("[")) {
                    currentIndent++
                }
            }

            val newText = formattedLines.joinToString("\n")

            val lastLineIndex = lines.size - 1
            val lastCharIndex = lines.last().length
            val fullDocRange = Range(Position(0, 0), Position(lastLineIndex, lastCharIndex))

            listOf(TextEdit(fullDocRange, newText))
        }
    }

    override fun signatureHelp(params: SignatureHelpParams): CompletableFuture<SignatureHelp> {
        return CompletableFuture.supplyAsync {
            val lineNumber = params.position.line
            val columnNumber = params.position.character

            val lines = currentText.lines()
            if (lineNumber >= lines.size) return@supplyAsync null

            val textBeforeCursor = lines[lineNumber].substring(0, columnNumber)

            val words = textBeforeCursor.split(Regex("\\s+")).filter { it.isNotEmpty() }

            val triggerWord = words.reversed()
                .find { LogoLanguage.SIGNATURES.containsKey(it.uppercase()) }
                ?.uppercase()

            if (triggerWord != null) {
                val signature = LogoLanguage.SIGNATURES[triggerWord]
                if (signature != null) {
                    return@supplyAsync SignatureHelp(listOf(signature), 0, 0)
                }
            }

            null
        }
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
        capabilities.setTextDocumentSync(TextDocumentSyncKind.Full)
        capabilities.setDefinitionProvider(true)

        capabilities.completionProvider = CompletionOptions()
        capabilities.setHoverProvider(true)
        capabilities.setRenameProvider(true)
        capabilities.setReferencesProvider(true)
        capabilities.setDocumentSymbolProvider(true)
        capabilities.setCodeActionProvider(true)
        capabilities.setDocumentHighlightProvider(true)
        capabilities.setDocumentFormattingProvider(true)

        val signatureOptions = SignatureHelpOptions(listOf(" "))
        capabilities.signatureHelpProvider = signatureOptions

        val legend = SemanticTokensLegend(SemanticTokensHelper.tokenTypesLegend, emptyList())
        val semanticTokensWithRegistrationOptions = SemanticTokensWithRegistrationOptions()
        semanticTokensWithRegistrationOptions.legend = legend
        semanticTokensWithRegistrationOptions.setFull(true) // Handle whole file at once

        capabilities.semanticTokensProvider = semanticTokensWithRegistrationOptions

        return CompletableFuture.completedFuture(InitializeResult(capabilities))
    }

    override fun getTextDocumentService() = textService
    override fun getWorkspaceService() = workspaceService
    override fun connect(client: LanguageClient) {
        textService.setClient(client)
    }

    override fun shutdown() = CompletableFuture.completedFuture<Any>(null)
    override fun exit() {}
}