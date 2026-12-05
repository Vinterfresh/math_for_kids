package com.kids.multitable.domain

enum class DifferenceKind {
    MATCH,
    REPLACEMENT,
    EXTRA_INPUT,
    MISSING_INPUT
}

data class TextDifference(
    val entered: String,
    val expected: String,
    val kind: DifferenceKind
)

object TextDifferenceEngine {
    fun compare(entered: String, expected: String): List<TextDifference> {
        val costs = Array(entered.length + 1) { IntArray(expected.length + 1) }
        for (i in 0..entered.length) costs[i][0] = i
        for (j in 0..expected.length) costs[0][j] = j

        for (i in 1..entered.length) {
            for (j in 1..expected.length) {
                val substitution = if (entered[i - 1] == expected[j - 1]) 0 else 1
                costs[i][j] = minOf(
                    costs[i - 1][j] + 1,
                    costs[i][j - 1] + 1,
                    costs[i - 1][j - 1] + substitution
                )
            }
        }

        val reversed = mutableListOf<TextDifference>()
        var i = entered.length
        var j = expected.length
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && entered[i - 1] == expected[j - 1] &&
                costs[i][j] == costs[i - 1][j - 1]
            ) {
                reversed += TextDifference(
                    entered = entered[i - 1].toString(),
                    expected = expected[j - 1].toString(),
                    kind = DifferenceKind.MATCH
                )
                i--
                j--
            } else if (i > 0 && j > 0 && costs[i][j] == costs[i - 1][j - 1] + 1) {
                reversed += TextDifference(
                    entered = entered[i - 1].toString(),
                    expected = expected[j - 1].toString(),
                    kind = DifferenceKind.REPLACEMENT
                )
                i--
                j--
            } else if (i > 0 && costs[i][j] == costs[i - 1][j] + 1) {
                reversed += TextDifference(
                    entered = entered[i - 1].toString(),
                    expected = "",
                    kind = DifferenceKind.EXTRA_INPUT
                )
                i--
            } else {
                reversed += TextDifference(
                    entered = "",
                    expected = expected[j - 1].toString(),
                    kind = DifferenceKind.MISSING_INPUT
                )
                j--
            }
        }

        return reversed.asReversed().fold(mutableListOf<TextDifference>()) { result, difference ->
            val previous = result.lastOrNull()
            if (previous?.kind == difference.kind) {
                result[result.lastIndex] = previous.copy(
                    entered = previous.entered + difference.entered,
                    expected = previous.expected + difference.expected
                )
            } else {
                result += difference
            }
            result
        }
    }
}
