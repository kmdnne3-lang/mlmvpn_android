package ca.psiphon

import android.content.Context

/**
 * Minimal stand-in for Psiphon's gomobile controller (psiphontunnel-2.0.39-ns.aar).
 *
 * The real Go core (libpgjni.so) is not shipped in this build, so [startTunneling]
 * always fails cleanly: the psiphon rung reports a failed attempt and the engine
 * ladder moves on, exactly as a dead server would.
 */
class PsiphonTunnel private constructor(private val host: HostService) {

    class Exception(message: String) : RuntimeException(message)

    interface HostService {
        fun getContext(): Context
        fun getPsiphonConfig(): String
        fun bindToDevice(fd: Long) {}
        fun onListeningSocksProxyPort(port: Int) {}
        fun onListeningHttpProxyPort(port: Int) {}
        fun onConnecting() {}
        fun onServerAlert(reason: String?, subject: String?, actionURLs: MutableList<String>?) {}
        fun onUpstreamProxyError(message: String?) {}
        fun onSocksProxyPortInUse(port: Int) {}
        fun onConnected() {}
        fun onExiting() {}
        fun onClientAddress(address: String?) {}
        fun onHomepage(homepage: String?) {}
        fun onClientRegion(region: String?) {}
        fun onAvailableEgressRegions(regions: MutableList<String>?) {}
        fun onConnectedServerRegion(region: String?) {}
        fun onBytesTransferred(sent: Long, received: Long) {}
        fun onDiagnosticMessage(message: String) {}
    }

    fun setVpnMode(mode: Boolean) { /* SOCKS mode only in this build */ }

    fun startTunneling(serverEntries: String) {
        throw Exception("Psiphon core is not shipped in this build")
    }

    fun stop() { /* nothing to stop */ }

    companion object {
        @JvmStatic
        fun newPsiphonTunnel(host: HostService): PsiphonTunnel = PsiphonTunnel(host)
    }
}
