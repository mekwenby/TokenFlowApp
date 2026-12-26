package xyz.mek030399.tokenflow.ui

import org.commonmark.node.Node

internal fun repairCjkStrongEmphasis(markdown: String, document: Node): String =
    xyz.mek030399.tokenflow.markdown.repairCjkStrongEmphasis(markdown, document)

private val providerCitationPattern = Regex("\uE200cite\uE202turn[a-zA-Z0-9_]+(?:\uE202turn[a-zA-Z0-9_]+)*\uE201")

/** These provider-local IDs carry no public source URL; do not invent a clickable reference. */
internal fun readableProviderCitations(value: String, unavailableLabel: String): String =
    providerCitationPattern.replace(value) { unavailableLabel }
