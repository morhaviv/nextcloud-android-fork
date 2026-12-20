/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.activity.settings

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Pkcs12ImportReaderTest {
    @Test
    fun readsFileAtLimit() {
        val content = byteArrayOf(1, 2, 3, 4)
        assertArrayEquals(content, Pkcs12ImportReader.read(content.inputStream(), content.size))
    }

    @Test
    fun rejectsFileLargerThanLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            Pkcs12ImportReader.read(ByteArray(5).inputStream(), 4)
        }
    }

    @Test
    fun rejectsEmptyFile() {
        assertThrows(IllegalArgumentException::class.java) {
            Pkcs12ImportReader.read(ByteArray(0).inputStream(), 4)
        }
    }
}
