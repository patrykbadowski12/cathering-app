package com.cateringplatform.menu.infrastructure

import jakarta.persistence.EntityListeners
import jakarta.persistence.MappedSuperclass
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

// TODO(T-009): copy of module-diet AuditableEntity until shared persistence code gets a common home.
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class AuditableEntity {
    @CreatedDate
    var createdOn: Instant? = null
        protected set

    @CreatedBy
    var createdBy: String? = null
        protected set

    @LastModifiedDate
    var modifiedOn: Instant? = null
        protected set

    @LastModifiedBy
    var modifiedBy: String? = null
        protected set

    protected fun markModified() {
        modifiedOn = Instant.now()
    }
}
