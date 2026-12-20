/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package com.owncloud.android.ui.activity.settings

import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.owncloud.android.R
import com.owncloud.android.lib.common.network.ManualClientCertificateStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ManualClientCertificateFragment : PreferenceFragmentCompat() {
    private val endpointHost: String
        get() = requireNotNull(requireArguments().getString(HOST_KEY))
    private val endpointPort: Int
        get() = requireArguments().getInt(PORT_KEY)

    private lateinit var status: Preference
    private lateinit var importPreference: Preference
    private lateinit var removePreference: Preference
    private var busy = false

    private val selectCertificate = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) showPasswordDialog(uri)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        val context = requireContext()
        preferenceScreen = preferenceManager.createPreferenceScreen(context)

        val description = Preference(context).apply {
            summary = getString(R.string.mtls_description, endpointHost, endpointPort)
            isSelectable = false
            isPersistent = false
        }
        status = Preference(context).apply {
            isSelectable = false
            isPersistent = false
        }
        importPreference = Preference(context).apply {
            setTitle(R.string.mtls_import)
            isPersistent = false
            setOnPreferenceClickListener {
                selectCertificate.launch(arrayOf("*/*"))
                true
            }
        }
        removePreference = Preference(context).apply {
            setTitle(R.string.mtls_remove)
            isPersistent = false
            setOnPreferenceClickListener {
                confirmRemoval()
                true
            }
        }
        listOf(description, status, importPreference, removePreference).forEach {
            preferenceScreen.addPreference(it)
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val configured = ManualClientCertificateStore.isConfigured(requireContext(), endpointHost, endpointPort)
        status.setSummary(if (configured) R.string.mtls_status_imported else R.string.mtls_status_keychain)
        importPreference.isEnabled = !busy
        removePreference.isEnabled = !busy && configured
    }

    private fun showPasswordDialog(uri: Uri) {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setHint(R.string.mtls_password)
            isSaveEnabled = false
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.mtls_password)
            .setView(input)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.mtls_import) { _, _ ->
                val password = CharArray(input.text.length) { input.text[it] }
                input.text.clear()
                importCertificate(uri, password)
            }
            .create()
            .apply { setOnDismissListener { input.text.clear() } }
            .show()
    }

    private fun importCertificate(uri: Uri, password: CharArray) {
        val application = requireContext().applicationContext
        val host = endpointHost
        val port = endpointPort
        runOperation(R.string.mtls_import_success, R.string.mtls_import_failed, cleanup = { password.fill('\u0000') }) {
            // The document grant is only used for the immediate import, never retained.
            val stream = checkNotNull(application.contentResolver.openInputStream(uri))
            val contents = stream.use {
                Pkcs12ImportReader.read(it, ManualClientCertificateStore.MAX_PKCS12_BYTES)
            }
            try {
                ManualClientCertificateStore.importCertificate(application, host, port, contents, password)
            } finally {
                contents.fill(0)
            }
        }
    }

    private fun confirmRemoval() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.mtls_remove)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.mtls_remove) { _, _ -> removeCertificate() }
            .show()
    }

    private fun removeCertificate() {
        val application = requireContext().applicationContext
        val host = endpointHost
        val port = endpointPort
        runOperation(R.string.mtls_remove_success, R.string.mtls_remove_failed) {
            ManualClientCertificateStore.remove(application, host, port)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun runOperation(
        @StringRes success: Int,
        @StringRes failure: Int,
        cleanup: () -> Unit = {},
        operation: () -> Unit
    ) {
        busy = true
        updateStatus()
        lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val result = try {
                    withContext(Dispatchers.IO) { operation() }
                    success
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    failure
                }
                if (isAdded) Toast.makeText(requireContext(), result, Toast.LENGTH_LONG).show()
            } finally {
                cleanup()
                busy = false
                if (isAdded) updateStatus()
            }
        }
    }

    companion object {
        private const val HOST_KEY = "host"
        private const val PORT_KEY = "port"

        fun create(host: String, port: Int) = ManualClientCertificateFragment().apply {
            arguments = Bundle().apply {
                putString(HOST_KEY, host)
                putInt(PORT_KEY, port)
            }
        }
    }
}
