package com.wolfyscript.viewportl.ui.modifier

/**
 * Reconciles two modifier stacks with the smallest amount of change possible:
 *
 * - Structurally equal entries are kept as-is: their nodes are reused untouched.
 * - The remaining entries are matched by modifier data class in a longest-common-subsequence
 *   pass, so their existing nodes are reused and merely updated with the new values.
 * - Everything left over is created (new stack slots) or detached (obsolete nodes).
 *
 * As the LCS pass preserves the relative order of matched entries and maximizes the number of
 * reused nodes, inserting or removing a modifier in the middle of the stack only touches that
 * modifier instead of rebuilding the whole stack.
 *
 * TODO: Untested
 */
@Deprecated("Untested")
internal object ModifierStackDiff {

    /**
     * What to do with the slot [newIndex] of the new stack.
     */
    sealed interface Op {

        val newIndex: Int

        /**
         * Reuses the node of the old entry [oldIndex].
         *
         * @param update Whether the old entry's data differs from the new entry, requiring
         * [ModifierData.update] to be applied to the reused node.
         */
        data class Reuse(override val newIndex: Int, val oldIndex: Int, val update: Boolean) : Op

        /**
         * Creates a new node for the new entry [newIndex].
         */
        data class Create(override val newIndex: Int) : Op

    }

    /**
     * @param ops One [Op] per slot of the new stack, in the order of the new stack.
     * @param removedOldIndices Indices into the old stack whose nodes matched no slot of the
     * new stack and must be detached and dropped.
     */
    class Plan(
        val ops: List<Op>,
        val removedOldIndices: List<Int>,
    )

    fun compute(prev: List<TypedModifier<*, *>>, next: List<TypedModifier<*, *>>): Plan {
        val oldCount = prev.size
        val newCount = next.size

        // The matched old index per new slot, or -1 for slots that need a new node.
        val matchedOld = IntArray(newCount) { -1 }
        val needsUpdate = BooleanArray(newCount)
        val usedOld = BooleanArray(oldCount)

        // Phase 1: Structurally equal entries are kept untouched. The greedy scan is maximal
        // per equality class and allows matched nodes to change position (e.g. swaps).
        for (newIndex in 0 until newCount) {
            val nextEntry = next[newIndex]
            for (oldIndex in 0 until oldCount) {
                if (!usedOld[oldIndex] && prev[oldIndex] == nextEntry) {
                    usedOld[oldIndex] = true
                    matchedOld[newIndex] = oldIndex
                    break
                }
            }
        }

        // Phase 2: Match the remaining entries by modifier data class via LCS, so their nodes
        // can be reused and updated in place. Equal entries never reach this phase (phase 1
        // matched them already), so every LCS pair requires an update.
        val unmatchedOld = (0 until oldCount).filter { !usedOld[it] }.toIntArray()
        val unmatchedNew = (0 until newCount).filter { matchedOld[it] == -1 }.toIntArray()
        if (unmatchedOld.isNotEmpty() && unmatchedNew.isNotEmpty()) {
            for ((oldIndex, newIndex) in matchByClass(unmatchedOld, unmatchedNew, prev, next)) {
                usedOld[oldIndex] = true
                matchedOld[newIndex] = oldIndex
                needsUpdate[newIndex] = true
            }
        }

        val ops = ArrayList<Op>(newCount)
        for (newIndex in 0 until newCount) {
            val oldIndex = matchedOld[newIndex]
            ops += if (oldIndex == -1) {
                Op.Create(newIndex)
            } else {
                Op.Reuse(newIndex, oldIndex, needsUpdate[newIndex])
            }
        }
        val removedOldIndices = (0 until oldCount).filter { !usedOld[it] }
        return Plan(ops, removedOldIndices)
    }

    /**
     * Longest-common-subsequence matching between the old indices in [oldIndices] and the new
     * indices in [newIndices], matched by equal modifier data class.
     *
     * @return The matched `(oldIndex, newIndex)` pairs, in increasing order on both sides.
     */
    private fun matchByClass(
        oldIndices: IntArray,
        newIndices: IntArray,
        prev: List<TypedModifier<*, *>>,
        next: List<TypedModifier<*, *>>,
    ): List<Pair<Int, Int>> {
        val rowCount = oldIndices.size
        val colCount = newIndices.size
        val prevClasses = Array(rowCount) { prev[oldIndices[it]].value::class }
        val nextClasses = Array(colCount) { next[newIndices[it]].value::class }

        val dp = Array(rowCount + 1) { IntArray(colCount + 1) }
        for (i in 1..rowCount) {
            val prevClass = prevClasses[i - 1]
            for (j in 1..colCount) {
                dp[i][j] = if (prevClass == nextClasses[j - 1]) {
                    dp[i - 1][j - 1] + 1
                } else {
                    maxOf(dp[i - 1][j], dp[i][j - 1])
                }
            }
        }

        val matches = mutableListOf<Pair<Int, Int>>()
        var i = rowCount
        var j = colCount
        while (i > 0 && j > 0) {
            when {
                prevClasses[i - 1] == nextClasses[j - 1] && dp[i][j] == dp[i - 1][j - 1] + 1 -> {
                    matches += oldIndices[i - 1] to newIndices[j - 1]
                    i--
                    j--
                }

                dp[i - 1][j] >= dp[i][j - 1] -> i--
                else -> j--
            }
        }
        matches.reverse()
        return matches
    }

}