package com.photopdf.converter.domain.pdf

import java.io.FilterOutputStream
import java.io.OutputStream

/** Counts the bytes written, because a PDF must record the byte offset of each of its objects. */
internal class CountingOutputStream(output: OutputStream) : FilterOutputStream(output) {

    var bytesWritten: Long = 0L
        private set

    override fun write(byte: Int) {
        out.write(byte)
        bytesWritten++
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        out.write(bytes, offset, length)
        bytesWritten += length
    }
}
