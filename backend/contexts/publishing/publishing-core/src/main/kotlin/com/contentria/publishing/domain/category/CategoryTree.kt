package com.contentria.publishing.domain.category

import com.contentria.publishing.domain.PublishingSchema
import com.contentria.publishing.domain.slug.Slugs
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.LockModeType
import jakarta.persistence.NamedQuery
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.util.Locale
import java.util.UUID

/**
 * 블로그의 전체 카테고리를 하나의 일관성 단위로 묶는 애그리거트 루트입니다 (docs/contexts/publishing/02-implementation.md, 애그리거트 경계).
 *
 * 트리 깊이, 형제 간 이름 중복, 삭제 가능 여부는 전체 트리를 기준으로만 판단할 수 있고 편집기도 트리 전체를 한 번에 저장하므로
 * 개별 카테고리가 아닌 트리를 애그리거트로 삼습니다. 블로그당 하나의 트리를 가지며 ID는 블로그 ID와 같습니다.
 *
 * 삭제 대상 카테고리에 게시글이 남아 있는지는 트리 내부에서 알 수 없으므로, 유스케이스가 먼저 [categoryIdsRemovedBy]로 대상을 확인해 검증한 뒤 [replaceWith]를 호출합니다.
 */
@Entity
@Table(name = "category_trees", schema = PublishingSchema.NAME)
// 카테고리 이름 변경이나 추가만 있는 저장에서도 루트 버전이 반드시 증가하도록 낙관적 강제 증분 잠금을 사용합니다.
// 카테고리가 연관 관계의 역방향에 위치하므로 이 설정이 없으면 루트 컬럼이 변하지 않을 때 버전이 유지됩니다.
@NamedQuery(
    name = "CategoryTree.findForEdit",
    query = "select t from CategoryTree t where t.id = ?1",
    lockMode = LockModeType.OPTIMISTIC_FORCE_INCREMENT,
)
class CategoryTree private constructor(id: UUID) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    val blogId: UUID
        get() = id

    /**
     * 동시 편집 시 나중 저장이 이전 변경을 덮어쓰지 않도록 보호하는 낙관적 잠금 버전입니다.
     * 최초 저장 전에는 null이며, Spring Data가 신규 엔티티 여부를 판별하는 기준으로도 사용됩니다.
     */
    @Version
    @Column(name = "version", nullable = false)
    var version: Long? = null
        protected set

    @OneToMany(mappedBy = "tree", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.LAZY)
    private val categoryList: MutableList<Category> = mutableListOf()

    /** 표시 순서에 따라 최상위 카테고리와 그 하위 카테고리를 차례로 나열한 목록입니다. */
    val categories: List<Category>
        get() {
            val byParent = categoryList.groupBy { it.parentId }
            return byParent[null].orEmpty().sortedBy { it.displayOrder }.flatMap { top ->
                listOf(top) + byParent[top.id].orEmpty().sortedBy { it.displayOrder }
            }
        }

    fun contains(categoryId: UUID): Boolean = categoryList.any { it.id == categoryId }

    /** [categoryId] 본인과 하위 카테고리 ID 집합을 반환합니다. 상위 카테고리 글 목록 조회 범위에 사용됩니다 (01-rules, 흐름 2). */
    fun withChildren(categoryId: UUID): Set<UUID> =
        categoryList.filter { it.id == categoryId || it.parentId == categoryId }.map { it.id }.toSet()

    /** [edit] 적용 시 삭제될 카테고리 ID 집합을 반환합니다. [replaceWith] 호출 전에 게시글 존재 여부를 확인할 때 사용합니다. */
    fun categoryIdsRemovedBy(edit: CategoryTreeEdit): Set<UUID> {
        val kept = edit.nodes.mapNotNull { existingIdOf(it.key) }.toSet()
        return categoryList.map { it.id }.filterNot { it in kept }.toSet()
    }

    /** 상태를 변경하지 않고 [edit]이 01-rules 흐름 2의 2~4번 규칙을 만족하는지 검증합니다. */
    fun validate(edit: CategoryTreeEdit) {
        plan(edit)
    }

    /** 트리 구성을 [edit] 상태로 교체합니다. 변경 전에 전체 편집 내용을 먼저 검증하므로 거부 시 기존 트리가 그대로 유지됩니다. */
    fun replaceWith(edit: CategoryTreeEdit) {
        val plan = plan(edit)

        val removed = categoryIdsRemovedBy(edit)
        categoryList.removeIf { it.id in removed }

        // 같은 편집 요청에서 새로 만든 상위 카테고리를 하위 카테고리가 참조할 수 있도록 ID를 먼저 확정합니다.
        val idOf = plan.associate { it.key to (existingIdOf(it.key) ?: Ids.newId()) }
        val previousNames = categoryList.associate { it.id to it.name }

        plan.forEach { node ->
            val id = idOf.getValue(node.key)
            val parentId = node.parentKey?.let(idOf::getValue)
            val existing = categoryList.firstOrNull { it.id == id }
            if (existing == null) {
                categoryList.add(Category(id, this, node.name, slug = "", parentId, node.order))
            } else {
                existing.place(node.name, parentId, node.order)
            }
        }
        assignSlugs(previousNames)
    }

    /** 현재 트리와 편집 내용을 대조하여 01-rules 흐름 2의 2~4번 규칙을 검증하고 배치 계획을 수립합니다. */
    private fun plan(edit: CategoryTreeEdit): List<PlannedNode> {
        val keys = mutableSetOf<String>()
        edit.nodes.forEach { if (!keys.add(it.key)) throw CategoryException.DuplicateKey(it.key) }
        val byKey = edit.nodes.associateBy { it.key }

        val planned = edit.nodes.map { node ->
            val name = node.name.trim()
            if (name.length !in 1..Category.NAME_MAX_LENGTH) throw CategoryException.InvalidName()
            node.parentKey?.let { parentKey ->
                val parent = byKey[parentKey] ?: throw parentMissing(node.key, parentKey)
                if (parent.parentKey != null) throw CategoryException.TooDeep(node.key)
            }
            node to name
        }

        planned.groupBy({ it.first.parentKey }, { it.second.lowercase(Locale.ROOT) }).values.forEach { siblings ->
            siblings.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.firstOrNull()
                ?.let { throw CategoryException.DuplicateName(it) }
        }

        val orderWithinParent = mutableMapOf<String?, Int>()
        return planned.map { (node, name) ->
            val order = orderWithinParent.merge(node.parentKey, 1, Int::plus)!! - 1
            PlannedNode(node.key, name, node.parentKey, order)
        }
    }

    /** 편집에서 제거된 카테고리를 부모로 지정한 경우 하위 카테고리를 남긴 채 삭제한 것으로 처리합니다 (흐름 2의 4번). */
    private fun parentMissing(key: String, parentKey: String): CategoryException =
        if (existingIdOf(parentKey) != null) CategoryException.ParentRemoved(key) else CategoryException.UnknownParent(key)

    /** 이름이 바뀌지 않은 카테고리는 기존 슬러그를 유지하고, 나머지는 트리 내에서 겹치지 않는 슬러그를 이름에서 새로 부여합니다. */
    private fun assignSlugs(previousNames: Map<UUID, String>) {
        val (unchanged, renamed) = categories.partition { previousNames[it.id] == it.name && it.slug.isNotEmpty() }
        val taken = unchanged.map { it.slug }.toMutableSet()
        renamed.forEach { category ->
            val base = Slugs.from(category.name, fallback = "category", maxLength = Category.SLUG_MAX_LENGTH)
            val slug = Slugs.nextAvailable(base, taken, Category.SLUG_MAX_LENGTH)
            category.assignSlug(slug)
            taken += slug
        }
    }

    /** 키가 현재 트리에 속한 기존 카테고리 ID이면 반환하고, 새 카테고리이거나 다른 트리의 키이면 null을 반환합니다. */
    private fun existingIdOf(key: String): UUID? =
        runCatching { UUID.fromString(key) }.getOrNull()?.takeIf { id -> categoryList.any { it.id == id } }

    private data class PlannedNode(val key: String, val name: String, val parentKey: String?, val order: Int)

    override fun equals(other: Any?): Boolean =
        this === other || (other is CategoryTree && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        /** 새 블로그를 위한 빈 카테고리 트리를 생성합니다. */
        fun createFor(blogId: UUID): CategoryTree = CategoryTree(blogId)
    }
}
