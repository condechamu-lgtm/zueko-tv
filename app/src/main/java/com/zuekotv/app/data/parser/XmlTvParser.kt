package com.zuekotv.app.data.parser

import android.util.Xml
import com.zuekotv.app.data.local.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.zip.GZIPInputStream

object XmlTvParser {

    suspend fun parseXmlTvStream(
        rawStream: InputStream,
        sourceId: Long,
        nowMs: Long = System.currentTimeMillis(),
        batchSize: Int = 1000,
        onBatch: suspend (List<EpgProgramEntity>) -> Unit
    ): Int {
        val buffered = BufferedInputStream(rawStream, 65_536)
        buffered.mark(4)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()

        val decodedStream: InputStream = if (b0 == 0x1f && b1 == 0x8b) {
            GZIPInputStream(buffered, 65_536)
        } else {
            buffered
        }

        val minEndMs = nowMs - 2 * 3600_000L
        val maxStartMs = nowMs + 24 * 3600_000L

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(decodedStream, null)

        // Display names map so channels matching display-name or id both resolve
        val batch = ArrayList<EpgProgramEntity>(batchSize)
        var inserted = 0

        var eventType = parser.eventType
        var inProgramme = false
        var progChannel = ""
        var progStart = 0L
        var progStop = 0L
        var progTitle = ""
        var progDesc = ""
        var currentTag = ""

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name ?: ""
                    if (currentTag.equals("programme", ignoreCase = true)) {
                        inProgramme = true
                        progChannel = parser.getAttributeValue(null, "channel").orEmpty().trim()
                        progStart = parseXmlTvDate(parser.getAttributeValue(null, "start"))
                        progStop = parseXmlTvDate(parser.getAttributeValue(null, "stop"))
                        progTitle = ""
                        progDesc = ""
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val txt = parser.text?.trim().orEmpty()
                        if (txt.isNotEmpty()) {
                            when {
                                currentTag.equals("title", ignoreCase = true) && progTitle.isEmpty() -> {
                                    progTitle = txt
                                }
                                currentTag.equals("desc", ignoreCase = true) && progDesc.isEmpty() -> {
                                    progDesc = txt
                                }
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val endTag = parser.name ?: ""
                    if (endTag.equals("programme", ignoreCase = true)) {
                        if (inProgramme &&
                            progChannel.isNotBlank() &&
                            progTitle.isNotBlank() &&
                            progStop >= minEndMs &&
                            progStart <= maxStartMs &&
                            progStop > progStart
                        ) {
                            batch.add(
                                EpgProgramEntity(
                                    sourceId = sourceId,
                                    channelId = progChannel,
                                    title = progTitle,
                                    description = progDesc,
                                    startTimeMs = progStart,
                                    endTimeMs = progStop
                                )
                            )
                            inserted++
                            if (batch.size >= batchSize) {
                                onBatch(ArrayList(batch))
                                batch.clear()
                            }
                        }
                        inProgramme = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        if (batch.isNotEmpty()) {
            onBatch(ArrayList(batch))
            batch.clear()
        }

        return inserted
    }

    private fun parseXmlTvDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        return runCatching {
            if (trimmed.contains(" ") || trimmed.length > 14) {
                val normalized = trimmed.replace(" ", "")
                val fmt = SimpleDateFormat("yyyyMMddHHmmssZ", Locale.US)
                fmt.parse(normalized)?.time ?: 0L
            } else {
                val padded = trimmed.padEnd(14, '0').take(14)
                val fmt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                fmt.parse(padded)?.time ?: 0L
            }
        }.getOrDefault(0L)
    }
}
