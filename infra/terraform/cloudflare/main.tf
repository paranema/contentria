# ==============================================================================
# R2 미디어 버킷 및 공개·보안·수명 주기 설정
# ==============================================================================

resource "cloudflare_r2_bucket" "media" {
  account_id    = var.account_id
  name          = var.media_bucket_name
  location      = var.media_bucket_location
  storage_class = "Standard"
  jurisdiction  = "default"
}

resource "cloudflare_r2_custom_domain" "media" {
  account_id   = var.account_id
  zone_id      = var.zone_id
  bucket_name  = cloudflare_r2_bucket.media.name
  jurisdiction = cloudflare_r2_bucket.media.jurisdiction
  domain       = var.media_custom_domain
  enabled      = true
  min_tls      = var.media_min_tls
}

resource "cloudflare_r2_bucket_cors" "media" {
  account_id   = var.account_id
  bucket_name  = cloudflare_r2_bucket.media.name
  jurisdiction = cloudflare_r2_bucket.media.jurisdiction

  rules = [
    {
      id = "allow-contentria-web"
      allowed = {
        origins = var.media_cors_allowed_origins
        methods = ["GET", "HEAD", "PUT"]
        headers = ["Content-Type", "Range"]
      }
      max_age_seconds = 3600
    }
  ]
}

resource "cloudflare_r2_bucket_lifecycle" "media" {
  account_id   = var.account_id
  bucket_name  = cloudflare_r2_bucket.media.name
  jurisdiction = cloudflare_r2_bucket.media.jurisdiction

  rules = [
    {
      id      = "default-multipart-abort"
      enabled = true
      conditions = {
        prefix = ""
      }
      abort_multipart_uploads_transition = {
        condition = {
          type    = "Age"
          max_age = var.multipart_abort_days * 86400
        }
      }
    },
    {
      id      = "expire-raw-videos"
      enabled = true
      conditions = {
        prefix = "raw/"
      }
      delete_objects_transition = {
        condition = {
          type    = "Age"
          max_age = var.raw_video_retention_days * 86400
        }
      }
    }
  ]
}

# ==============================================================================
# 영상 변환 파이프라인 (Cloudflare Queues + R2 이벤트 알림)
# ==============================================================================

resource "cloudflare_queue" "video_transcode_dlq" {
  account_id = var.account_id
  queue_name = var.video_dlq_name
}

resource "cloudflare_queue" "video_transcode" {
  account_id = var.account_id
  queue_name = var.video_queue_name
}

resource "cloudflare_queue_consumer" "video_transcode" {
  account_id        = var.account_id
  queue_id          = cloudflare_queue.video_transcode.queue_id
  type              = "http_pull"
  dead_letter_queue = cloudflare_queue.video_transcode_dlq.queue_name

  settings = {
    max_retries           = var.video_queue_max_retries
    visibility_timeout_ms = var.video_queue_visibility_timeout_ms
  }
}

resource "cloudflare_r2_bucket_event_notification" "video_raw" {
  account_id   = var.account_id
  bucket_name  = cloudflare_r2_bucket.media.name
  jurisdiction = cloudflare_r2_bucket.media.jurisdiction
  queue_id     = cloudflare_queue.video_transcode.queue_id

  rules = [
    {
      actions     = ["PutObject", "CompleteMultipartUpload", "CopyObject"]
      prefix      = "raw/"
      description = "원본 영상(raw/) 생성 시 영상 변환 작업 큐로 알림을 전달합니다."
    }
  ]

  depends_on = [cloudflare_queue_consumer.video_transcode]
}

# ==============================================================================
# 환경별 웹 DNS 레코드 (선택)
# ==============================================================================

resource "cloudflare_dns_record" "web" {
  for_each = var.web_dns_records

  zone_id = var.zone_id
  name    = each.value.name
  type    = each.value.type
  content = each.value.content
  proxied = each.value.proxied
  ttl     = each.value.ttl
  comment = each.value.comment
}
