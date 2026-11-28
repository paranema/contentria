package com.contentria.publishing.domain.category

import com.contentria.shared.exception.DomainException

sealed class CategoryException(message: String) : DomainException(message) {

    class InvalidName :
        CategoryException("A category name is 1-${Category.NAME_MAX_LENGTH} characters")

    /** 카테고리가 하위 카테고리 아래에 배치되어 최대 2단계 깊이를 초과했을 때 발생합니다 (01-rules, 흐름 2의 2번). */
    class TooDeep(key: String) :
        CategoryException("Category $key sits under a sub-category; the tree is two levels deep")

    /** 같은 상위 카테고리 아래에 동일한 이름의 카테고리가 중복될 때 발생합니다 (01-rules, 흐름 2의 3번). */
    class DuplicateName(name: String) :
        CategoryException("Two categories under the same parent are called $name")

    /** 하위 카테고리가 여전히 참조하고 있는 상위 카테고리를 삭제하려 할 때 발생합니다 (01-rules, 흐름 2의 4번). */
    class ParentRemoved(key: String) :
        CategoryException("Category $key stays under a category that is being removed")

    class UnknownParent(key: String) :
        CategoryException("Category $key names a parent that is not in the tree")

    class DuplicateKey(key: String) :
        CategoryException("The edit lists $key twice")
}
