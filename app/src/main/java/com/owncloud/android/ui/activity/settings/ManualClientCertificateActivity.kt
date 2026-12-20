/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.activity.settings

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.commit
import com.nextcloud.client.account.UserAccountManagerImpl
import com.owncloud.android.R

class ManualClientCertificateActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.apply {
            setTitle(R.string.mtls_title)
            setDisplayHomeAsUpEnabled(true)
        }

        if (savedInstanceState == null) {
            val server = UserAccountManagerImpl.fromContext(this).user.server.uri
            val host = server?.host
            if (host == null || !server.scheme.equals("https", ignoreCase = true)) {
                Toast.makeText(this, R.string.mtls_invalid_server, Toast.LENGTH_LONG).show()
                finish()
                return
            }

            val port = if (server.port == -1) DEFAULT_HTTPS_PORT else server.port
            supportFragmentManager.commit {
                replace(android.R.id.content, ManualClientCertificateFragment.create(host, port))
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        private const val DEFAULT_HTTPS_PORT = 443
    }
}
