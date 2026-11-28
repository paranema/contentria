package com.contentria.publishing.application.provided

import com.contentria.shared.exception.DomainException

/** 단일 애그리거트가 아닌 유스케이스 수준에서 판별하는 도메인 예외입니다. */
sealed class PublishingUseCaseException(message: String) : DomainException(message) {

    /** 계정이 활성 상태가 아니거나 회원 컨텍스트에서 찾을 수 없는 경우 발생합니다 (01-rules, 전제 6). */
    class BloggerNotActive :
        PublishingUseCaseException("This account cannot write")

    class BlogNotFound :
        PublishingUseCaseException("No blog has this address")

    /** 블로그 소유자가 아닌 사용자가 변경을 시도할 때 발생합니다 (01-rules, 공통, 소유 확인). */
    class NotBlogOwner :
        PublishingUseCaseException("Only the blog's owner can change it")

    /** 이미 다른 블로그가 사용 중인 슬러그일 때 발생합니다 (01-rules, 흐름 1의 5번). */
    class BlogSlugTaken :
        PublishingUseCaseException("Another blog uses this address")

    /** 회원당 최대 블로그 개설 한도를 초과했을 때 발생합니다 (01-rules, 흐름 1의 2번). */
    class BlogLimitReached :
        PublishingUseCaseException("A member has at most three blogs")

    /** 삭제하려는 카테고리에 게시글이 남아 있을 때 발생합니다 (01-rules, 흐름 2의 5번). */
    class CategoriesInUse :
        PublishingUseCaseException("A category being removed still has posts")

    /**
     * 게시글이 존재하지 않거나 열람 권한이 없을 때 발생합니다.
     * 임시 저장 글의 존재 여부를 노출하지 않도록 두 경우에 동일한 응답을 반환합니다 (01-rules, 공통, 숨긴 것의 응답).
     */
    class PostNotFound :
        PublishingUseCaseException("No such post")

    /** 지정한 카테고리가 해당 블로그 소속이 아닐 때 발생합니다 (01-rules, 흐름 3의 3번). */
    class CategoryNotInBlog :
        PublishingUseCaseException("The category belongs to another blog")

    /** 같은 블로그의 다른 게시글이 현재 사용 중이거나 과거에 사용했던 슬러그일 때 발생합니다 (01-rules, 글 slug, 고유성). */
    class PostSlugTaken :
        PublishingUseCaseException("Another post of this blog uses or used this address")

    class CategoryNotFound :
        PublishingUseCaseException("The blog has no category at this address")

    /** 페이지 번호가 0 미만이거나 허용 범위를 벗어났을 때 발생합니다. */
    class InvalidPage :
        PublishingUseCaseException("The page number is not valid")

    /** 편집기가 불러온 이후에 카테고리 트리가 이미 변경되었을 때 발생합니다. */
    class StaleCategoryTree :
        PublishingUseCaseException("The categories were changed elsewhere; reload and edit again")

    /** 본문에 포함된 이미지 수가 허용 한도(20개)를 초과했을 때 발생합니다 (01-rules, 처음 정하는 값). */
    class TooManyImages :
        PublishingUseCaseException("A post shows at most 20 images")
}
