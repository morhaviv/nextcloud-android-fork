/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.activity.settings

import java.io.InputStream

internal object Pkcs12ImportReader {
    fun read(input: InputStream, maxBytes: Int): ByteArray {
        require(maxBytes in 1 until Int.MAX_VALUE)
        val buffer = ByteArray(maxBytes + 1)
        try {
            var size = 0
            while (size < buffer.size) {
                val count = input.read(buffer, size, buffer.size - size)
                if (count == -1) break
                if (count == 0) {
                    val byte = input.read()
                    if (byte == -1) break
                    buffer[size++] = byte.toByte()
                } else {
                    size += count
                }
            }
            require(size in 1..maxBytes) { "Invalid PKCS#12 file size" }
            return buffer.copyOf(size)
        } finally {
            buffer.fill(0)
        }
    }
}
