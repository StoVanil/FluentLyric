package io.github.zennmn.fluentplayer.core

enum class RepeatMode(val label: String) {
    LIST("列表循环"),
    ONE("单曲循环"),
    SHUFFLE("随机播放");

    fun next(): RepeatMode = when (this) {
        LIST -> ONE
        ONE -> SHUFFLE
        SHUFFLE -> LIST
    }
}

data class TrackItem(
    val id: String,
    val uriString: String,
    val isDemo: Boolean = false,
    val metadata: AudioMetadata = AudioMetadata(),
    val ncmSongId: Long? = null,
    val artworkUrl: String? = null,
    val ncmArtistId: Long = 0L,
    val ncmAlbumId: Long = 0L,
    val folderPath: String = "",
    val folderName: String = "",
    val localFilePath: String? = null,
    val sourceId: String = "local",
) {
    val displayTitle: String
        get() = metadata.title.ifBlank { metadata.fileName.ifBlank { "未知曲目" } }

    val displayArtist: String
        get() = metadata.artist.ifBlank { "未知艺术家" }

    val qualityBadge: String
        get() = buildString {
            append(metadata.containerFormat.substringBefore(" /").ifBlank { "AUDIO" })
            if (metadata.bitDepth >= 24) append(" ${metadata.bitDepth}b")
        }
}

data class PlaybackQueueState(
    val items: List<TrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val repeatMode: RepeatMode = RepeatMode.LIST,
    val shuffleOrder: List<Int> = emptyList(),
    val shufflePos: Int = 0,
    val priorityNextIds: List<String> = emptyList(),
) {
    val currentTrack: TrackItem?
        get() = items.getOrNull(currentIndex)

    private fun buildShuffleOrder(size: Int, anchorIndex: Int, random: kotlin.random.Random): Pair<List<Int>, Int> {
        if (size <= 0) return emptyList<Int>() to 0
        val safeAnchor = anchorIndex.coerceIn(0, size - 1)
        val rest = (0 until size).filter { it != safeAnchor }.shuffled(random)
        return (listOf(safeAnchor) + rest) to 0
    }

    private fun isShuffleOrderValid(): Boolean =
        shuffleOrder.size == items.size &&
            shufflePos in shuffleOrder.indices &&
            shuffleOrder[shufflePos] == currentIndex &&
            shuffleOrder.all { it in items.indices }

    fun ensureShuffleOrder(random: kotlin.random.Random = kotlin.random.Random.Default): PlaybackQueueState {
        if (repeatMode != RepeatMode.SHUFFLE || items.isEmpty()) return this
        if (isShuffleOrderValid()) return this
        val anchor = if (currentIndex in items.indices) currentIndex else 0
        val (order, pos) = buildShuffleOrder(items.size, anchor, random)
        return copy(currentIndex = anchor, shuffleOrder = order, shufflePos = pos)
    }

    fun addTracks(newItems: List<TrackItem>, selectFirstAdded: Boolean = false): PlaybackQueueState {
        if (newItems.isEmpty()) return this
        val existingUris = items.mapTo(HashSet()) { it.uriString }
        val uniqueNew = newItems.filter { existingUris.add(it.uriString) }
        if (uniqueNew.isEmpty()) {
            return if (selectFirstAdded) {
                val targetUri = newItems.first().uriString
                val idx = items.indexOfFirst { it.uriString == targetUri }
                if (idx >= 0) selectTrackIndex(idx) else this
            } else this
        }
        val startNewIdx = items.size
        val merged = items + uniqueNew
        val nextIndex = when {
            selectFirstAdded -> startNewIdx
            currentIndex !in merged.indices -> 0
            else -> currentIndex
        }
        if (repeatMode != RepeatMode.SHUFFLE) {
            return copy(items = merged, currentIndex = nextIndex, shuffleOrder = emptyList(), shufflePos = 0)
        }
        val addedIndices = (startNewIdx until merged.size).shuffled()
        val updatedOrder = if (shuffleOrder.size == items.size && shuffleOrder.all { it in items.indices }) {
            shuffleOrder + addedIndices
        } else {
            buildShuffleOrder(merged.size, nextIndex, kotlin.random.Random.Default).first
        }
        val updatedPos = updatedOrder.indexOf(nextIndex).coerceAtLeast(0)
        return copy(items = merged, currentIndex = nextIndex, shuffleOrder = updatedOrder, shufflePos = updatedPos)
    }

    private fun selectTrackIndex(idx: Int): PlaybackQueueState {
        if (idx !in items.indices) return this
        if (repeatMode != RepeatMode.SHUFFLE) {
            return copy(currentIndex = idx)
        }
        if (isShuffleOrderValid()) {
            val foundPos = shuffleOrder.indexOf(idx)
            if (foundPos >= 0) return copy(currentIndex = idx, shufflePos = foundPos)
        }
        val (order, pos) = buildShuffleOrder(items.size, idx, kotlin.random.Random.Default)
        return copy(currentIndex = idx, shuffleOrder = order, shufflePos = pos)
    }

    fun updateMetadata(trackId: String, metadata: AudioMetadata): PlaybackQueueState {
        val idx = items.indexOfFirst { it.id == trackId }
        if (idx < 0) return this
        val updated = items.toMutableList()
        updated[idx] = updated[idx].copy(metadata = metadata)
        return copy(items = updated)
    }

    fun selectTrack(trackId: String): PlaybackQueueState {
        val idx = items.indexOfFirst { it.id == trackId }
        return if (idx >= 0) selectTrackIndex(idx) else this
    }

    fun removeTrack(trackId: String): PlaybackQueueState {
        val idx = items.indexOfFirst { it.id == trackId }
        if (idx < 0) return this
        val updated = items.toMutableList().apply { removeAt(idx) }
        val nextIndex = when {
            updated.isEmpty() -> -1
            idx < currentIndex -> currentIndex - 1
            idx == currentIndex -> currentIndex.coerceAtMost(updated.lastIndex)
            else -> currentIndex
        }
        val newOrder = if (repeatMode == RepeatMode.SHUFFLE && updated.isNotEmpty()) {
            shuffleOrder.filter { it != idx }.map { if (it > idx) it - 1 else it }
                .takeIf { it.size == updated.size }
                ?: buildShuffleOrder(updated.size, nextIndex, kotlin.random.Random.Default).first
        } else emptyList()
        val newPos = if (newOrder.isNotEmpty()) newOrder.indexOf(nextIndex).coerceAtLeast(0) else 0
        val nextPriority = priorityNextIds.filter { id -> id != trackId && updated.any { it.id == id } }
        return copy(items = updated, currentIndex = nextIndex, shuffleOrder = newOrder, shufflePos = newPos, priorityNextIds = nextPriority)
    }

    fun moveTrack(fromIndex: Int, toIndex: Int): PlaybackQueueState {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return this
        val updated = items.toMutableList()
        val moved = updated.removeAt(fromIndex)
        updated.add(toIndex, moved)
        val nextCurrent = when {
            currentIndex == fromIndex -> toIndex
            fromIndex < currentIndex && toIndex >= currentIndex -> currentIndex - 1
            fromIndex > currentIndex && toIndex <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        val remappedOrder = if (repeatMode == RepeatMode.SHUFFLE && shuffleOrder.size == items.size) {
            shuffleOrder.map { oldIdx ->
                when {
                    oldIdx == fromIndex -> toIndex
                    fromIndex < toIndex && oldIdx in (fromIndex + 1)..toIndex -> oldIdx - 1
                    fromIndex > toIndex && oldIdx in toIndex until fromIndex -> oldIdx + 1
                    else -> oldIdx
                }
            }
        } else emptyList()
        val newPos = if (remappedOrder.isNotEmpty()) remappedOrder.indexOf(nextCurrent).coerceAtLeast(0) else 0
        return copy(items = updated, currentIndex = nextCurrent, shuffleOrder = remappedOrder, shufflePos = newPos)
    }

    fun moveTrackToNext(trackId: String): PlaybackQueueState {
        val from = items.indexOfFirst { it.id == trackId }
        if (from < 0 || items.size <= 1 || from == currentIndex) return this
        val target = when {
            currentIndex < 0 -> 0
            from < currentIndex -> currentIndex
            else -> (currentIndex + 1).coerceAtMost(items.lastIndex)
        }
        val moved = moveTrack(from, target)
        val updatedPriority = (moved.priorityNextIds.filter { it != trackId } + trackId)
        val finalOrder = if (moved.repeatMode == RepeatMode.SHUFFLE && moved.isShuffleOrderValid()) {
            val targetIdx = moved.items.indexOfFirst { it.id == trackId }
            if (targetIdx >= 0) {
                val mOrder = moved.shuffleOrder.toMutableList()
                mOrder.remove(targetIdx)
                val curPos = mOrder.indexOf(moved.currentIndex).coerceAtLeast(0)
                val insertPos = (curPos + updatedPriority.size.coerceAtLeast(1)).coerceAtMost(mOrder.size)
                mOrder.add(insertPos, targetIdx)
                mOrder
            } else moved.shuffleOrder
        } else moved.shuffleOrder
        val finalPos = if (finalOrder.isNotEmpty()) finalOrder.indexOf(moved.currentIndex).coerceAtLeast(0) else 0
        return moved.copy(shuffleOrder = finalOrder, shufflePos = finalPos, priorityNextIds = updatedPriority)
    }

    fun insertNext(track: TrackItem): PlaybackQueueState {
        val existingIdx = items.indexOfFirst { it.uriString == track.uriString || it.id == track.id }
        if (existingIdx >= 0) {
            return moveTrackToNext(items[existingIdx].id)
        }
        if (items.isEmpty()) {
            return copy(items = listOf(track), currentIndex = 0, shuffleOrder = listOf(0), shufflePos = 0, priorityNextIds = emptyList())
        }
        val insertPos = (currentIndex + 1).coerceIn(0, items.size)
        val updated = items.toMutableList().apply { add(insertPos, track) }
        val nextCurrent = if (currentIndex < 0) 0 else currentIndex
        val updatedPriority = priorityNextIds.filter { it != track.id } + track.id
        val newOrder = if (repeatMode == RepeatMode.SHUFFLE && shuffleOrder.size == items.size) {
            val shifted = shuffleOrder.map { if (it >= insertPos) it + 1 else it }.toMutableList()
            val curPos = shifted.indexOf(nextCurrent).coerceAtLeast(0)
            shifted.add((curPos + updatedPriority.size.coerceAtLeast(1)).coerceAtMost(shifted.size), insertPos)
            shifted
        } else emptyList()
        val newPos = if (newOrder.isNotEmpty()) newOrder.indexOf(nextCurrent).coerceAtLeast(0) else 0
        return copy(items = updated, currentIndex = nextCurrent, shuffleOrder = newOrder, shufflePos = newPos, priorityNextIds = updatedPriority)
    }

    fun shuffleUpcoming(random: kotlin.random.Random = kotlin.random.Random.Default): PlaybackQueueState {
        if (items.size <= 2) return this
        val split = (currentIndex + 1).coerceIn(0, items.size)
        if (split >= items.lastIndex) return this
        val head = items.subList(0, split)
        val tail = items.subList(split, items.size).shuffled(random)
        val merged = head + tail
        return if (repeatMode == RepeatMode.SHUFFLE) {
            val (order, pos) = buildShuffleOrder(merged.size, currentIndex, random)
            copy(items = merged, shuffleOrder = order, shufflePos = pos)
        } else {
            copy(items = merged)
        }
    }

    fun clearExceptCurrent(): PlaybackQueueState {
        val current = currentTrack ?: return copy(items = emptyList(), currentIndex = -1, shuffleOrder = emptyList(), shufflePos = 0, priorityNextIds = emptyList())
        return copy(items = listOf(current), currentIndex = 0, shuffleOrder = if (repeatMode == RepeatMode.SHUFFLE) listOf(0) else emptyList(), shufflePos = 0, priorityNextIds = emptyList())
    }

    fun cycleRepeatMode(random: kotlin.random.Random = kotlin.random.Random.Default): PlaybackQueueState {
        val nextMode = repeatMode.next()
        return if (nextMode == RepeatMode.SHUFFLE && items.isNotEmpty()) {
            val anchor = if (currentIndex in items.indices) currentIndex else 0
            val (order, pos) = buildShuffleOrder(items.size, anchor, random)
            copy(repeatMode = nextMode, currentIndex = anchor, shuffleOrder = order, shufflePos = pos)
        } else {
            copy(repeatMode = nextMode, shuffleOrder = emptyList(), shufflePos = 0)
        }
    }

    private fun firstValidPriorityNextIndex(): Int {
        val currentId = currentTrack?.id
        for (id in priorityNextIds) {
            if (id == currentId) continue
            val idx = items.indexOfFirst { it.id == id }
            if (idx >= 0) return idx
        }
        return -1
    }

    /**
     * Deterministic next index matching [advanceToNext] so CoverSwipeCarousel preload,
     * prefetch, and actual skip ALWAYS agree in SHUFFLE mode.
     * Priority "play next" items always take precedence over SHUFFLE.
     */
    fun peekNextIndex(autoAdvance: Boolean = false): Int {
        if (items.isEmpty()) return -1
        if (items.size == 1) return 0
        if (!(autoAdvance && repeatMode == RepeatMode.ONE)) {
            val priorityIdx = firstValidPriorityNextIndex()
            if (priorityIdx >= 0) return priorityIdx
        }
        return when (repeatMode) {
            RepeatMode.ONE -> if (autoAdvance && currentIndex in items.indices) currentIndex else (currentIndex + 1) % items.size
            RepeatMode.LIST -> (currentIndex + 1).mod(items.size)
            RepeatMode.SHUFFLE -> {
                if (isShuffleOrderValid()) {
                    shuffleOrder[(shufflePos + 1).mod(shuffleOrder.size)]
                } else {
                    (currentIndex + 1).mod(items.size)
                }
            }
        }
    }

    /**
     * Deterministic previous index matching [retreatToPrevious] in SHUFFLE mode.
     */
    fun peekPreviousIndex(): Int {
        if (items.isEmpty()) return -1
        if (items.size == 1) return 0
        return if (repeatMode == RepeatMode.SHUFFLE && isShuffleOrderValid()) {
            shuffleOrder[(shufflePos - 1).mod(shuffleOrder.size)]
        } else {
            if (currentIndex <= 0) items.lastIndex else currentIndex - 1
        }
    }

    fun advanceToNext(autoAdvance: Boolean): PlaybackQueueState {
        if (items.isEmpty()) return this
        val prepared = ensureShuffleOrder()
        if (prepared.items.size == 1) return prepared.copy(currentIndex = 0, shufflePos = 0, priorityNextIds = emptyList())
        if (!(autoAdvance && prepared.repeatMode == RepeatMode.ONE)) {
            val priorityIdx = prepared.firstValidPriorityNextIndex()
            if (priorityIdx >= 0) {
                val targetId = prepared.items[priorityIdx].id
                val remainingPriority = prepared.priorityNextIds.filter { id ->
                    id != targetId && id != prepared.currentTrack?.id && prepared.items.any { it.id == id }
                }
                val newShufflePos = if (prepared.repeatMode == RepeatMode.SHUFFLE && prepared.isShuffleOrderValid()) {
                    prepared.shuffleOrder.indexOf(priorityIdx).coerceAtLeast(0)
                } else prepared.shufflePos
                return prepared.copy(
                    currentIndex = priorityIdx,
                    shufflePos = newShufflePos,
                    priorityNextIds = remainingPriority,
                )
            }
        }
        return when (prepared.repeatMode) {
            RepeatMode.ONE -> {
                val idx = if (autoAdvance && prepared.currentIndex in prepared.items.indices) prepared.currentIndex else (prepared.currentIndex + 1).mod(prepared.items.size)
                prepared.copy(currentIndex = idx)
            }
            RepeatMode.LIST -> prepared.copy(currentIndex = (prepared.currentIndex + 1).mod(prepared.items.size))
            RepeatMode.SHUFFLE -> {
                val nextPos = (prepared.shufflePos + 1).mod(prepared.shuffleOrder.size)
                prepared.copy(currentIndex = prepared.shuffleOrder[nextPos], shufflePos = nextPos)
            }
        }
    }

    fun retreatToPrevious(): PlaybackQueueState {
        if (items.isEmpty()) return this
        val prepared = ensureShuffleOrder()
        if (prepared.items.size == 1) return prepared.copy(currentIndex = 0, shufflePos = 0)
        return if (prepared.repeatMode == RepeatMode.SHUFFLE && prepared.isShuffleOrderValid()) {
            val prevPos = (prepared.shufflePos - 1).mod(prepared.shuffleOrder.size)
            prepared.copy(currentIndex = prepared.shuffleOrder[prevPos], shufflePos = prevPos)
        } else {
            val idx = if (prepared.currentIndex <= 0) prepared.items.lastIndex else prepared.currentIndex - 1
            prepared.copy(currentIndex = idx)
        }
    }

    fun nextIndex(autoAdvance: Boolean, randomInt: (Int) -> Int = { (Math.random() * it).toInt() }): Int {
        if (items.isEmpty()) return -1
        if (items.size == 1) return 0
        if (!(autoAdvance && repeatMode == RepeatMode.ONE)) {
            val priorityIdx = firstValidPriorityNextIndex()
            if (priorityIdx >= 0) return priorityIdx
        }
        return when (repeatMode) {
            RepeatMode.ONE -> if (autoAdvance && currentIndex in items.indices) currentIndex else (currentIndex + 1) % items.size
            RepeatMode.LIST -> (currentIndex + 1).mod(items.size)
            RepeatMode.SHUFFLE -> {
                if (isShuffleOrderValid()) {
                    shuffleOrder[(shufflePos + 1).mod(shuffleOrder.size)]
                } else {
                    val pick = randomInt(items.size - 1).coerceIn(0, items.size - 2)
                    if (pick >= currentIndex && currentIndex >= 0) pick + 1 else pick
                }
            }
        }
    }

    fun previousIndex(): Int = peekPreviousIndex()

    fun filter(query: String): List<TrackItem> {
        val q = query.trim()
        if (q.isEmpty()) return items
        return items.filter { track ->
            track.displayTitle.contains(q, ignoreCase = true) ||
                track.displayArtist.contains(q, ignoreCase = true) ||
                track.metadata.album.contains(q, ignoreCase = true) ||
                track.metadata.fileName.contains(q, ignoreCase = true)
        }
    }
}
