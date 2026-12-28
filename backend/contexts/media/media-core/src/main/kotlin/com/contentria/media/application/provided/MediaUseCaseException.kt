package com.contentria.media.application.provided

import com.contentria.shared.exception.DomainException

/** 단일 이미지 엔티티의 불변식이 아니라 유스케이스 수준에서 판별하는 예외입니다. */
sealed class MediaUseCaseException(message: String) : DomainException(message) {

    /** 타인의 이미지는 존재하지 않는 이미지와 동일하게 응답합니다 (`01-rules` 흐름 2의 1번, 흐름 5의 1번). */
    class ImageNotFound :
        MediaUseCaseException("No such image")

    /** 회원별 일일 업로드 용량 한도를 초과했을 때 발생합니다 (`01-rules` 흐름 1의 3번). */
    class DailyLimitReached :
        MediaUseCaseException("A member uploads at most 100MB a day")

    /** 브라우저가 스토리지에 파일 업로드를 아직 완료하지 않았을 때 발생합니다 (`01-rules` 흐름 2의 3번). */
    class UploadMissing :
        MediaUseCaseException("The file is not in the storage yet")

    /** 업로드된 파일이 선언한 이미지 형식과 일치하지 않을 때 발생하며, 해당 이미지와 기록은 즉시 삭제됩니다 (`01-rules` 흐름 2의 4번). */
    class ContentMismatch :
        MediaUseCaseException("The file is not the declared image format")

    /** OpenAI API 키가 설정되지 않아 AI 썸네일 생성을 사용할 수 없을 때 발생합니다. */
    class AiThumbnailDisabled :
        MediaUseCaseException("AI thumbnail generation is not configured")

    /** 회원별 일일 AI 썸네일 생성 횟수 한도를 초과했을 때 발생합니다. */
    class AiThumbnailDailyLimitReached(val dailyLimit: Int) :
        MediaUseCaseException("A member generates at most $dailyLimit AI thumbnails a day")

    /** 썸네일 생성을 위한 글 제목이 너무 짧거나 비어 있을 때 발생합니다. */
    class AiThumbnailTitleTooShort :
        MediaUseCaseException("A post title must be at least 5 characters to generate an AI thumbnail")

    /** 외부 이미지 생성 API 호출이나 응답 디코딩에 실패했을 때 발생합니다. */
    class AiThumbnailGenerationFailed :
        MediaUseCaseException("Failed to generate AI thumbnail image")
}
