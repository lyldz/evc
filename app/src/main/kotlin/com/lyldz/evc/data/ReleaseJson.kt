package com.lyldz.evc.data

import com.lyldz.evc.domain.ReleaseAsset
import org.json.JSONObject

/** GitHub "latest release" yanıtındaki indirilebilir dosyalar. */
fun parseReleaseAssets(json: String): List<ReleaseAsset> =
    JSONObject(json).getJSONArray("assets")
        .objects { ReleaseAsset(it.optString("name"), it.optString("browser_download_url")) }
        .filter { it.url.isNotEmpty() }
