package ai.pi.jetbrains.ide

/**
 * A minimal JSON writer. The context file is a handful of fields, so encoding it by hand is
 * cheaper than depending on a JSON library that may or may not be on the classpath of a given
 * JetBrains IDE.
 */
internal object PiJson {

    const val NULL: String = "null"

    fun obj(vararg fields: Pair<String, String>): String =
        fields.joinToString(separator = ",", prefix = "{", postfix = "}") { (key, value) -> "${str(key)}:$value" }

    fun arr(values: List<String>): String = values.joinToString(separator = ",", prefix = "[", postfix = "]")

    fun num(value: Number): String = value.toString()

    fun strOrNull(value: String?): String = value?.let(::str) ?: NULL

    fun str(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when {
                ch == '"' -> sb.append("\\\"")
                ch == '\\' -> sb.append("\\\\")
                ch == '\n' -> sb.append("\\n")
                ch == '\r' -> sb.append("\\r")
                ch == '\t' -> sb.append("\\t")
                ch == '\b' -> sb.append("\\b")
                ch == '\u000C' -> sb.append("\\f")
                // Control characters, plus the separators that trip up JSON.parse in JS runtimes.
                ch < ' ' || ch == '\u2028' || ch == '\u2029' ->
                    sb.append("\\u").append(String.format("%04x", ch.code))

                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
