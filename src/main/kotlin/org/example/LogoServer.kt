package org.example

import org.eclipse.lsp4j.*
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.*
import java.util.concurrent.CompletableFuture

class LogoTextDocumentService : TextDocumentService {
    override fun didOpen(params: DidOpenTextDocumentParams) {
        val uri = params.textDocument.uri
        System.err.println("SUCCESS! IntelliJ opened LOGO file: $uri")
    }

    override fun didChange(params: DidChangeTextDocumentParams) {}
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