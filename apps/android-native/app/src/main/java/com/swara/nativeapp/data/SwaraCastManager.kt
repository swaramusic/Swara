package com.swara.nativeapp.data

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class DlnaDevice(
    val id: String,
    val name: String,
    val controlUrl: String,
    val location: String
)

object SwaraCastManager {
    private val http = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    fun openSystemOutputSwitcher(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 30) {
            Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").apply {
                putExtra("package_name", context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    suspend fun discoverDlnaRenderers(timeoutMs: Int = 1800): List<DlnaDevice> =
        withContext(Dispatchers.IO) {
            val locations = linkedSetOf<String>()
            runCatching {
                DatagramSocket().use { sock ->
                    sock.soTimeout = timeoutMs
                    val query = (
                        "M-SEARCH * HTTP/1.1\r\n" +
                            "HOST: 239.255.255.250:1900\r\n" +
                            "MAN: \"ssdp:discover\"\r\n" +
                            "MX: 2\r\n" +
                            "ST: urn:schemas-upnp-org:service:AVTransport:1\r\n\r\n"
                        ).toByteArray(Charsets.UTF_8)
                    val addr = InetAddress.getByName("239.255.255.250")
                    sock.send(DatagramPacket(query, query.size, addr, 1900))
                    val buf = ByteArray(2048)
                    val end = System.currentTimeMillis() + timeoutMs
                    while (System.currentTimeMillis() < end) {
                        val pkt = DatagramPacket(buf, buf.size)
                        val received = runCatching {
                            sock.receive(pkt)
                            true
                        }.getOrDefault(false)
                        if (!received) break
                        val msg = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val loc = Regex(
                            "(?im)^LOCATION:\\s*(.+)$"
                        ).find(msg)?.groupValues?.get(1)?.trim()
                        if (!loc.isNullOrBlank()) locations.add(loc)
                    }
                }
            }
            locations.mapNotNull { fetchDeviceDescription(it) }.distinctBy { it.controlUrl }
        }

    internal fun parseDeviceXml(xml: String, location: String): DlnaDevice? {
        val name = Regex("<friendlyName>([^<]+)</friendlyName>")
            .find(xml)?.groupValues?.get(1)?.trim() ?: return null
        val avSection = Regex("<service>.*?AVTransport:1.*?</service>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.value ?: return null
        val rawCtrl = Regex("<controlURL>([^<]+)</controlURL>")
            .find(avSection)?.groupValues?.get(1)?.trim() ?: return null
        val base = URL(location)
        val fullCtrl = if (rawCtrl.startsWith("http")) {
            rawCtrl
        } else {
            val path = if (rawCtrl.startsWith("/")) rawCtrl else "/$rawCtrl"
            "${base.protocol}://${base.authority}$path"
        }
        return DlnaDevice(
            id = fullCtrl,
            name = name,
            controlUrl = fullCtrl,
            location = location
        )
    }

    private fun fetchDeviceDescription(location: String): DlnaDevice? = runCatching {
        val req = Request.Builder().url(location).build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@use null
            parseDeviceXml(res.body?.string().orEmpty(), location)
        }
    }.getOrNull()

    suspend fun castStreamToDlna(
        device: DlnaDevice,
        streamUrl: String,
        title: String,
        artist: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val escUrl = escapeXml(streamUrl)
            val escTitle = escapeXml(title)
            val escArtist = escapeXml(artist)
            val didl = escapeXml(
                "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" " +
                    "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" " +
                    "xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\">" +
                    "<item id=\"0\" parentID=\"0\" restricted=\"1\">" +
                    "<dc:title>$escTitle</dc:title><dc:creator>$escArtist</dc:creator>" +
                    "<upnp:class>object.item.audioItem.musicTrack</upnp:class>" +
                    "<res protocolInfo=\"http-get:*:audio/mp4:*\">$escUrl</res>" +
                    "</item></DIDL-Lite>"
            )
            val setUriBody = soapEnvelope(
                "SetAVTransportURI",
                "<InstanceID>0</InstanceID><CurrentURI>$escUrl</CurrentURI>" +
                    "<CurrentURIMetaData>$didl</CurrentURIMetaData>"
            )
            postSoap(device.controlUrl, "SetAVTransportURI", setUriBody)
            val playBody = soapEnvelope(
                "Play",
                "<InstanceID>0</InstanceID><Speed>1</Speed>"
            )
            postSoap(device.controlUrl, "Play", playBody)
            "Diputar di ${device.name}"
        }
    }

    private fun soapEnvelope(action: String, inner: String): String =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
            "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body><u:$action xmlns:u=\"urn:schemas-upnp-org:service:AVTransport:1\">" +
            "$inner</u:$action></s:Body></s:Envelope>"

    private fun postSoap(controlUrl: String, action: String, body: String) {
        val req = Request.Builder()
            .url(controlUrl)
            .header("Content-Type", "text/xml; charset=\"utf-8\"")
            .header("SOAPACTION", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
            .post(body.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("DLNA HTTP ${res.code}")
        }
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
