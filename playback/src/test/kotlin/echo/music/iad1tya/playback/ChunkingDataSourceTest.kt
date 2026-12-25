package echo.music.iad1tya.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChunkingDataSourceTest {
  @Test(expected = IOException::class)
  fun readPropagatesTransportErrors() {
    val source = ChunkingDataSource(ThrowingDataSource(), chunkSize = 4)
    source.open(DataSpec(Uri.parse("https://example.test/audio")))
    source.read(ByteArray(4), 0, 4)
  }

  @Test
  fun readsAcrossBoundedChunksWithoutLosingBytes() {
    val expected = "abcdefghij".encodeToByteArray()
    val source = ChunkingDataSource(ByteArrayDataSource(expected), chunkSize = 4)
    source.open(
      DataSpec.Builder()
        .setUri(Uri.parse("https://example.test/audio"))
        .setLength(expected.size.toLong())
        .build()
    )

    val actual = ArrayList<Byte>()
    val buffer = ByteArray(3)
    while (true) {
      val count = source.read(buffer, 0, buffer.size)
      if (count == C.RESULT_END_OF_INPUT) break
      repeat(count) { actual += buffer[it] }
    }

    assertArrayEquals(expected, actual.toByteArray())
  }

  private class ThrowingDataSource : DataSource {
    override fun addTransferListener(transferListener: TransferListener) = Unit
    override fun open(dataSpec: DataSpec): Long = C.LENGTH_UNSET.toLong()
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
      throw IOException("connection reset")
    override fun getUri(): Uri? = null
    override fun close() = Unit
  }

  private class ByteArrayDataSource(private val data: ByteArray) : DataSource {
    private var position = 0
    private var limit = 0

    override fun addTransferListener(transferListener: TransferListener) = Unit

    override fun open(dataSpec: DataSpec): Long {
      position = dataSpec.position.toInt()
      val requested =
        if (dataSpec.length == C.LENGTH_UNSET.toLong()) data.size - position
        else dataSpec.length.toInt()
      limit = minOf(data.size, position + requested)
      return (limit - position).toLong()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
      if (position >= limit) return C.RESULT_END_OF_INPUT
      val count = minOf(length, limit - position)
      data.copyInto(buffer, offset, position, position + count)
      position += count
      return count
    }

    override fun getUri(): Uri? = null
    override fun close() = Unit
  }
}