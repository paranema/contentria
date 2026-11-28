package com.contentria.media.adapter.required.image

import com.contentria.media.application.required.ImageCleaner
import org.springframework.stereotype.Component
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/**
 * JDK 표준 `ImageIO`만으로 픽셀을 디코딩한 뒤 재인코딩하여 EXIF, IPTC, XMP 및 썸네일 메타데이터를 제거합니다 (`docs/design-notes/media-upload-hardening.md`, 3).
 * 웹 표시 크기에서는 품질 `0.9`로도 원본과 시각적 차이가 드러나지 않습니다.
 */
@Component
class ImageIoCleaner : ImageCleaner {

    override fun jpegWithoutMetadata(jpeg: ByteArray): ByteArray? {
        val pixels = try {
            ImageIO.read(ByteArrayInputStream(jpeg))
        } catch (e: IOException) {
            // CMYK 등 ImageIO가 디코딩하지 못하는 일부 JPEG는 잘못된 파일과 동일하게 거부합니다.
            null
        } ?: return null

        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        val output = ByteArrayOutputStream()
        try {
            ImageIO.createImageOutputStream(output).use { stream ->
                writer.output = stream
                val param = writer.defaultWriteParam.apply {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = QUALITY
                }
                writer.write(null, IIOImage(pixels, null, null), param)
            }
        } finally {
            writer.dispose()
        }
        return output.toByteArray()
    }

    private companion object {
        const val QUALITY = 0.9f
    }
}
