package org.example

import org.eclipse.lsp4j.*
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.*
import java.util.concurrent.CompletableFuture

class LogoTextDocumentService : TextDocumentService {
    private fun processText(text: String) {
        val lexer = LogoTokenizer(text)
        val tokens = lexer.tokenize()

        val parser = LogoParser(tokens)
        val parsedAst = parser.parse()

        System.err.println("--- Built AST tree ---")
        parsedAst.procedures.forEach { proc ->
            System.err.println("Found def: ${proc.name} Line ${proc.nameLine}, Col ${proc.nameColumn})")
        }
    }

    override fun didOpen(params: DidOpenTextDocumentParams) {
        val uri = params.textDocument.uri
        System.err.println("SUCCESS! IntelliJ opened LOGO file: $uri")
        val codeText = params.textDocument.text
        processText(codeText)
    }

    override fun didChange(params: DidChangeTextDocumentParams) {
        val newText = params.contentChanges.first().text
        processText(newText)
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
        return CompletableFuture.completedFuture(InitializeResult(capabilities))
    }

    override fun getTextDocumentService() = textService
    override fun getWorkspaceService() = workspaceService
    override fun connect(client: LanguageClient) {}
    override fun shutdown() = CompletableFuture.completedFuture<Any>(null)
    override fun exit() {}
}