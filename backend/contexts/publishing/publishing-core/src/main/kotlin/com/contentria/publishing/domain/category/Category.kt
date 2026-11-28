package com.contentria.publishing.domain.category

import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import com.contentria.publishing.domain.PublishingSchema
import java.util.UUID

/**
 * 블로그의 개별 카테고리 엔티티입니다. [CategoryTree] 애그리거트에 속하며 트리를 통해서만 접근합니다.
 * 모든 변경은 [CategoryTree.replaceWith]를 거치므로 내부 변경 메서드는 internal로 제한합니다.
 *
 * 상위 카테고리는 같은 애그리거트 안에서 항상 전체 목록과 함께 로드되므로 연관 관계 대신 ID로 보관합니다.
 */
@Entity
@Table(
    name = "categories",
    schema = PublishingSchema.NAME,
    // 전체 트리 저장 시 기존 카테고리 삭제보다 새 슬러그 삽입이 먼저 실행될 수 있으므로 마이그레이션에서 커밋 시점 검증(DEFERRABLE)으로 설정합니다.
    uniqueConstraints = [UniqueConstraint(name = "uq_categories_tree_slug", columnNames = ["tree_id", "slug"])],
)
class Category internal constructor(
    id: UUID,
    tree: CategoryTree,
    name: String,
    slug: String,
    parentId: UUID?,
    displayOrder: Int,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tree_id", nullable = false, updatable = false)
    internal val tree: CategoryTree = tree

    @Column(name = "name", nullable = false, length = NAME_MAX_LENGTH)
    var name: String = name
        protected set

    @Column(name = "slug", nullable = false, length = SLUG_MAX_LENGTH)
    var slug: String = slug
        protected set

    /** 상위 카테고리 ID이며, 최상위 카테고리인 경우 null입니다. */
    @Column(name = "parent_id")
    var parentId: UUID? = parentId
        protected set

    /** 같은 상위 카테고리를 가진 형제 카테고리 내에서의 0부터 시작하는 표시 순서입니다. */
    @Column(name = "display_order", nullable = false)
    var displayOrder: Int = displayOrder
        protected set

    internal fun place(name: String, parentId: UUID?, displayOrder: Int) {
        this.name = name
        this.parentId = parentId
        this.displayOrder = displayOrder
    }

    internal fun assignSlug(slug: String) {
        this.slug = slug
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Category && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {
        const val NAME_MAX_LENGTH = 30
        const val SLUG_MAX_LENGTH = 50
    }
}
