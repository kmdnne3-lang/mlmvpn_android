package com.wsnet.lib

/**
 * Minimal stand-in for Windscribe's WSNet gomobile core.
 *
 * The real core is not shipped in this build. Every entry point throws
 * [LinkageError], which the engine already catches (`catch (_: LinkageError)`)
 * and turns into a clean "core unavailable" error, so the Windscribe method
 * simply reports that it cannot start.
 */
class WSNet private constructor() {

    companion object {
        @JvmStatic
        fun initialize(
            appId: String?, deviceName: String?, version: String?, installationId: String?,
            protocolVersion: String?, client: String?, debug: Boolean, language: String?,
            nativeSettings: String?, logCallback: (String) -> Unit, record: Boolean, secret: String?
        ): Boolean = throw LinkageError("WSNet core is not shipped in this build")

        @JvmStatic
        fun instance(): WSNet = throw LinkageError("WSNet core is not shipped in this build")
    }

    fun serverAPI(): WSNetServerAPI = throw LinkageError("WSNet core is not shipped in this build")
    fun advancedParameters(): WSNetAdvancedParameters = throw LinkageError("WSNet core is not shipped in this build")
    fun dnsResolver(): WSNetDnsResolver = throw LinkageError("WSNet core is not shipped in this build")
    fun setConnectivityState(online: Boolean) { throw LinkageError("WSNet core is not shipped in this build") }
    fun setIsConnectedToVpnState(connected: Boolean) { throw LinkageError("WSNet core is not shipped in this build") }
    fun currentPersistentSettings(): String = throw LinkageError("WSNet core is not shipped in this build")
}

class WSNetServerAPI {
    fun setIgnoreSslErrors(ignore: Boolean) { throw LinkageError("WSNet core is not shipped in this build") }
    fun resetFailover() { throw LinkageError("WSNet core is not shipped in this build") }
    fun session(token: String?, a: String?, b: String?, c: Int, backup: Int, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun getServers(token: String?, backup: Int, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun getLocations(token: String?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun portMap(token: String?, timeout: Int, protocols: Array<String>?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun authTokenLogin(username: String?, remember: Boolean, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun login(username: String?, password: String?, twoFa: String?, token: String?, answer: String?, mm: FloatArray?, dmm: FloatArray?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun deleteSession(token: String?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun confirmEmail(token: String?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun addEmail(token: String?, email: String?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun wgConfigsInit(token: String?, publicKey: String?, force: Boolean, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun serverCredentials(token: String?, wireguard: Boolean, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")
    fun serverConfigs(token: String?, cb: WSNetCancelableCallback?): WSNetCancelableCallback =
        throw LinkageError("WSNet core is not shipped in this build")

    fun interface Function1 : WSNetCancelableCallback {
        override fun cancel() {}
        fun onCompletion(code: Int, json: String)
    }
}

class WSNetAdvancedParameters {
    fun setLogApiResponce(enabled: Boolean) { throw LinkageError("WSNet core is not shipped in this build") }
    val isLogApiResponce: Boolean get() = false
    fun setSuppressBridgeApiTokenRequest(suppress: Boolean) { throw LinkageError("WSNet core is not shipped in this build") }
    fun setAPIExtraTLSPadding(padding: Boolean) { throw LinkageError("WSNet core is not shipped in this build") }
}

class WSNetDnsResolver {
    fun setDnsServers(servers: Array<String>?) { throw LinkageError("WSNet core is not shipped in this build") }
}

interface WSNetCancelableCallback {
    fun cancel()
}
