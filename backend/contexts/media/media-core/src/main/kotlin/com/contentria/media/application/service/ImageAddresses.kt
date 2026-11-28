package com.contentria.media.application.service

import com.contentria.media.domain.image.ImageFormat
import com.contentria.media.domain.image.Media
import java.util.UUID

/**
 * 공개 기본 도메인 뒤에 객체 키를 결합하여 미디어의 공개 URL을 생성하고 판별합니다 (`02-implementation`, 저장소의 주소).
 * 어떤 URL이 미디어 컨텍스트 소속인지는 이곳에서만 판별하며, 퍼블리싱 컨텍스트는 기본 도메인을 알지 못합니다.
 */
class ImageAddresses(publicBaseUrl: String) {

    private val base = publicBaseUrl.trimEnd('/')

    private val ownAddress = Regex(
        "^" + Regex.escape("$base/${Media.KEY_PREFIX}/") +
            "([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.(" +
            ImageFormat.entries.joinToString("|") { it.extension } + ")$",
    )

    fun urlOf(media: Media): String = urlOfKey(media.storedKey)

    /** 영상의 플레이리스트와 포스터를 포함해 버킷 객체를 공개 도메인 주소로 변환합니다. */
    fun urlOfKey(key: String): String = "$base/$key"

    /** URL이 가리키는 이미지 ID를 추출하며, 미디어 컨텍스트 소속 이미지 주소가 아니면 `null`을 반환합니다. */
    fun mediaIdOf(url: String): UUID? = ownAddress.matchEntire(url.trim())?.let { UUID.fromString(it.groupValues[1]) }
}
