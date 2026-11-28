package com.contentria.app.api

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.UUID
import javax.imageio.ImageIO

/** 업로드 준비·전송·완료 과정을 모두 마친 이미지 정보입니다. */
data class UploadedImage(val id: UUID, val url: String)

/** 에디터 동작과 동일하게 소형 PNG 이미지를 준비, 저장소 업로드, 완료 처리합니다. */
fun TestBrowser.uploadPng(): UploadedImage {
    val png = pngBytes()
    val prepared = post("/media/uploads", """{"contentType":"image/png","sizeBytes":${png.size},"fileName":"a.png"}""")
    check(prepared.statusCode() == 201) { prepared.body() }
    check(putToStorage(prepared.field("uploadUrl"), "image/png", png).statusCode() == 200)
    check(post("/media/${prepared.field("mediaId")}/complete", "").statusCode() == 200)
    return UploadedImage(UUID.fromString(prepared.field("mediaId")), prepared.field("imageUrl"))
}

/** 서명된 업로드 URL로 파일 바이트를 직접 PUT 전송합니다. */
fun putToStorage(uploadUrl: String, contentType: String, bytes: ByteArray): HttpResponse<String> =
    storageHttp.send(
        HttpRequest.newBuilder(URI.create(uploadUrl)).header("Content-Type", contentType).PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)).build(),
        HttpResponse.BodyHandlers.ofString(),
    )

fun pngBytes(): ByteArray = encodeImage(BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB), "png")

fun encodeImage(image: BufferedImage, format: String): ByteArray =
    ByteArrayOutputStream().also { ImageIO.write(image, format, it) }.toByteArray()

private val storageHttp: HttpClient = HttpClient.newHttpClient()
