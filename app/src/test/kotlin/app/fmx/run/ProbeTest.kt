package app.fmx.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProbeTest {
    @Test
    fun aTurnedVideoSwapsWidthAndHeight() {
        val json =
            """
            {"format":{"duration":"12.5"},
             "streams":[{"index":0,"codec_type":"video","codec_name":"h264","width":1920,"height":1080,
                         "avg_frame_rate":"30000/1001",
                         "side_data_list":[{"rotation":-90}]}]}
            """.trimIndent()
        val info = parseProbe(json)
        assertEquals(1080, info?.width)
        assertEquals(1920, info?.height)
        assertTrue(info?.hasVideo == true)
    }

    @Test
    fun aCoverPictureIsNotVideo() {
        val json =
            """
            {"format":{"duration":"180.0"},
             "streams":[{"index":0,"codec_type":"audio","codec_name":"mp3","sample_rate":"44100"},
                        {"index":1,"codec_type":"video","codec_name":"mjpeg","width":600,"height":600,
                         "disposition":{"attached_pic":1}}]}
            """.trimIndent()
        val info = parseProbe(json)
        assertFalse(info?.hasVideo == true)
        assertTrue(info?.hasAudio == true)
        assertEquals(44_100, info?.sampleRate)
    }

    @Test
    fun brokenJsonGivesNothing() {
        assertNull(parseProbe("not json at all"))
        assertNull(parseProbe("[]"))
    }

    @Test
    fun theFrameRateIsTheDivisionItSays() {
        val json =
            """
            {"format":{"duration":10},
             "streams":[{"codec_type":"video","width":1280,"height":720,"avg_frame_rate":"25/1"}]}
            """.trimIndent()
        assertEquals(25.0, parseProbe(json)?.fps ?: 0.0, 0.000001)
    }

    @Test
    fun theNamesInTheTagsAreFound() {
        val json =
            """
            {"format":{"duration":200,"tags":{"title":"Song","ARTIST":"Someone"}},
             "streams":[{"codec_type":"audio","sample_rate":"48000"}]}
            """.trimIndent()
        val tags = parseProbe(json)?.tags ?: emptyMap()
        assertEquals("Song", tags["title"])
        assertEquals("Someone", tags["artist"])
    }
}
