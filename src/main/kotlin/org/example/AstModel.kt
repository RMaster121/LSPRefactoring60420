package org.example

sealed class AstNode {
    abstract val line: Int
    abstract val column: Int
}

data class LogoProgram(
    val procedures: List<ProcedureDeclaration>,
    val variables: List<VariableDeclaration>
)

data class ProcedureDeclaration(
    override val name: String,
    override val nameLine: Int,
    override val nameColumn: Int,
    override val line: Int,
    override val column: Int
) : AstNode(), Declaration

data class VariableDeclaration(
    override val name: String,
    override val nameLine: Int,
    override val nameColumn: Int,
    override val line: Int,
    override val column: Int
) : AstNode(), Declaration

interface Declaration {
    val name: String
    val nameLine: Int
    val nameColumn: Int
}