package com.contentria.publishing.domain.blog

import com.contentria.shared.exception.DomainException

sealed class BlogException(message: String) : DomainException(message) {

    class InvalidSlug(value: String) :
        BlogException("A blog slug is ${Blog.SLUG_MIN_LENGTH}-${Blog.SLUG_MAX_LENGTH} lowercase letters, digits and single hyphens: $value")

    /** 플랫폼이 자체 용도로 예약한 주소를 사용하려 할 때 발생합니다 (01-rules, 흐름 1의 4번). */
    class ReservedSlug(value: String) :
        BlogException("The blog address $value is reserved")

    class InvalidTitle :
        BlogException("A blog title is 1-${Blog.TITLE_MAX_LENGTH} characters")

    class InvalidDescription(length: Int) :
        BlogException("A blog description is at most ${Blog.DESCRIPTION_MAX_LENGTH} characters, was $length")
}
