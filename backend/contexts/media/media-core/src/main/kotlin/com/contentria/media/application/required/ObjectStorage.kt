package com.contentria.media.application.required

import java.net.URI
import java.nio.file.Path
import java.time.Duration

/**
 * 미디어 파일이 저장되는 오브젝트 스토리지 포트입니다 (`docs/contexts/media/02-implementation.md`, 포트와 어댑터).
 * 객체 키 규칙은 미디어 컨텍스트 도메인이 결정하며, 어댑터는 도메인 구조를 알지 못합니다.
 */
interface ObjectStorage {

    /** 브라우저가 [validFor] 동안 지정된 키·Content-Type·크기의 단일 객체만 PUT 업로드할 수 있는 Presigned URL을 발급합니다. */
    fun uploadUrl(key: String, contentType: String, sizeBytes: Long, validFor: Duration): URI

    /** 객체 전체 바이트를 읽어 반환하며, 객체가 존재하지 않으면 `null`을 반환합니다. */
    fun read(key: String): ByteArray?

    fun write(key: String, bytes: ByteArray, contentType: String)

    /** 객체를 삭제하며, 대상이 이미 없더라도 정상 완료됩니다. */
    fun delete(key: String)

    /** 영상 원본은 최대 500MB에 달하므로 메모리에 적재하지 않고 [target] 파일로 직접 스트리밍 다운로드합니다. */
    fun download(key: String, target: Path)

    fun upload(key: String, source: Path, contentType: String)

    /** 영상 트랜스코딩 산출물처럼 키가 [prefix]로 시작하는 모든 객체를 삭제합니다. */
    fun deletePrefix(prefix: String)
}

/** 이미지를 재인코딩하여 메타데이터를 제거하고 순수 픽셀만 남기는 포트입니다 (`01-rules` 흐름 2의 5번). */
interface ImageCleaner {

    /** 메타데이터가 제거된 JPEG 바이트 배열을 반환하며, 유효한 이미지로 디코딩할 수 없으면 `null`을 반환합니다. */
    fun jpegWithoutMetadata(jpeg: ByteArray): ByteArray?
}
