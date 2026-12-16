package com.simplecityapps.ktaglib

import androidx.annotation.Keep

/** The timestamp unit used by an ID3v2 SYLT frame. */
@Keep
enum class LyricsTimestampFormat(val id3Value: Int) {
    UNKNOWN(0),
    ABSOLUTE_MPEG_FRAMES(1),
    ABSOLUTE_MILLISECONDS(2);

    companion object {
        internal fun fromId3Value(value: Int): LyricsTimestampFormat =
            entries.firstOrNull { it.id3Value == value } ?: UNKNOWN
    }
}

/** The semantic type of text stored in an ID3v2 SYLT frame. */
@Keep
enum class LyricsContentType(val id3Value: Int) {
    OTHER(0),
    LYRICS(1),
    TEXT_TRANSCRIPTION(2),
    MOVEMENT(3),
    EVENTS(4),
    CHORD(5),
    TRIVIA(6),
    WEBPAGE_URLS(7),
    IMAGE_URLS(8);

    companion object {
        internal fun fromId3Value(value: Int): LyricsContentType =
            entries.firstOrNull { it.id3Value == value } ?: OTHER
    }
}

/** One timestamped text entry in an ID3v2 SYLT frame. */
@Keep
data class SynchronizedLyricLine(
    /** Timestamp in the unit specified by [SynchronizedLyrics.timestampFormat]. */
    val timestamp: Long,
    val text: String,
) {
    init {
        require(timestamp in 0..0xFFFF_FFFFL) { "SYLT timestamps must fit an unsigned 32-bit integer" }
    }
}

/**
 * Structured contents of one ID3v2 SYLT (synchronized lyrics) frame.
 *
 * SYLT is currently supported for MPEG audio files (normally MP3). The language is a three-letter
 * ISO-639-2 code. TagLib stores the timestamps as unsigned 32-bit values; their unit is defined by
 * [timestampFormat].
 */
@Keep
data class SynchronizedLyrics(
    val language: String,
    val description: String = "",
    val contentType: LyricsContentType = LyricsContentType.LYRICS,
    val timestampFormat: LyricsTimestampFormat = LyricsTimestampFormat.ABSOLUTE_MILLISECONDS,
    val lines: List<SynchronizedLyricLine>,
) {
    internal constructor(
        language: String,
        description: String,
        contentTypeId: Int,
        timestampFormatId: Int,
        lines: List<SynchronizedLyricLine>,
    ) : this(
        language,
        description,
        LyricsContentType.fromId3Value(contentTypeId),
        LyricsTimestampFormat.fromId3Value(timestampFormatId),
        lines,
    )

    init {
        require(language.length == 3 && language.all { it in 'A'..'Z' || it in 'a'..'z' }) {
            "language must be a three-letter ISO-639-2 code"
        }
    }
}
