package com.contentria.publishing.domain.category

/**
 * 편집기가 표시 순서대로 제출한 전체 카테고리 트리 편집 명세입니다 (01-rules, 흐름 2).
 *
 * 각 노드의 [Node.key]는 기존 카테고리 ID이거나 새 카테고리를 위한 임시 키이며, [Node.parentKey]는 상위 노드의 키를 가리킵니다.
 * 기존 트리에 있었으나 목록에서 빠진 카테고리는 삭제 대상이 됩니다.
 */
data class CategoryTreeEdit(val nodes: List<Node>) {

    data class Node(val key: String, val name: String, val parentKey: String? = null)
}
