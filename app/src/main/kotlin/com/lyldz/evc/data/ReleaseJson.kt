package com.lyldz.evc.data

import com.lyldz.evc.domain.ReleaseAsset
import org.json.JSONObject

/** GitHub "latest release" yanıtındaki indirilebilir dosyalar. */
fun parseReleaseAssets(json: String): List<ReleaseAsset> =
    JSONObject(json).getJSONArray("assets")
        .objects { asset ->
            val name = asset.optStringOrNull("name")
            val url = asset.optStringOrNull("browser_download_url")
            if (name == null || url == null) null else ReleaseAsset(name, url)
        }
        .filterNotNull()
        .filter { it.url.isNotEmpty() }
