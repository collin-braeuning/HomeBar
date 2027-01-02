package com.homebar.reporting

/**
 * Something that went wrong without a crash. [name] and the keys of [details] come from the fixed
 * reports table (specs/029-error-reporting/contracts/error-reports.md), and a value is a number or a
 * text from a closed set, never anything a person entered or chose, an entry's id or a message.
 */
data class ErrorReport(val name: String, val details: Map<String, Any> = emptyMap())

/** The `error` detail of a store failure: the short class name, never the message (PAN-059). */
fun Throwable.errorType(): String = this::class.java.simpleName.ifEmpty { "Throwable" }
