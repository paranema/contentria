pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
    includeBuild("build-logic")
}

rootProject.name = "backend"

include("shared-kernel")
include("platform:architecture-rules", "platform:messaging")
include("contexts:member:member-api", "contexts:member:member-core")
include("contexts:publishing:publishing-api", "contexts:publishing:publishing-core")
include("contexts:interaction:interaction-api", "contexts:interaction:interaction-core")
include("contexts:media:media-api", "contexts:media:media-core")
include("contexts:analytics:analytics-api", "contexts:analytics:analytics-core")
include("contexts:notification:notification-api", "contexts:notification:notification-core")
include("contexts:coffeechat:coffeechat-api", "contexts:coffeechat:coffeechat-core")
include("contexts:curation:curation-api", "contexts:curation:curation-core")
include("apps:api", "apps:batch", "apps:worker", "apps:migrator")
