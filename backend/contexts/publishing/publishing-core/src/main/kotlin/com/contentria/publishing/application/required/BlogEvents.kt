package com.contentria.publishing.application.required

import com.contentria.publishing.api.event.BlogDeleted

interface BlogEvents {
    fun deleted(event: BlogDeleted)
}
